#!/usr/bin/env python3
"""Evaluate Dev -> Beta -> Stable release channel promotion rules."""

from __future__ import annotations

import json
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
from typing import Callable, Iterable, Optional

TAG_RE = re.compile(
    r"^v(?P<major>\d+)\.(?P<minor>\d+)\.(?P<patch>\d+)(?:-(?P<stage>dev|beta|rc)\.?(?P<num>\d+))?$",
    re.IGNORECASE,
)
BUGFIX_RE = re.compile(r"(?i)(?:^|\s)(?:fix|hotfix|bugfix)(?:\([^)]*\))?:|修复|\bbug\b")
FEATURE_RE = re.compile(r"(?i)(?:^|\s)(?:feat|refactor)(?:\([^)]*\))?:|新增|新功能|重构")
ISSUE_REF_RE = re.compile(r"(?i)(?:close[sd]?|fix(?:e[sd])?|resolve[sd]?)\s+#(\d+)")

HOLD_MARKER = "[hold]"
FORCE_BETA_MARKER = "[force-beta]"
READY_STABLE_MARKER = "[ready-stable]"


@dataclass(frozen=True)
class ParsedTag:
    tag_name: str
    major: int
    minor: int
    patch: int
    stage: str  # "dev", "beta", "rc", or "stable"
    stage_num: int

    @property
    def base_version(self) -> str:
        return f"{self.major}.{self.minor}.{self.patch}"

    @property
    def base_tuple(self) -> tuple[int, int, int]:
        return (self.major, self.minor, self.patch)


@dataclass(frozen=True)
class PromotionDecision:
    should_promote: bool
    target_tag: str = ""
    target_ref: str = ""
    target_channel: str = ""
    promotion_note: str = ""


def parse_tag(tag_name: str) -> Optional[ParsedTag]:
    m = TAG_RE.match(tag_name.strip())
    if not m:
        return None
    stage = (m.group("stage") or "stable").lower()
    stage_num = int(m.group("num") or 0)
    return ParsedTag(
        tag_name=tag_name.strip(),
        major=int(m.group("major")),
        minor=int(m.group("minor")),
        patch=int(m.group("patch")),
        stage=stage,
        stage_num=stage_num,
    )


def parse_iso_utc(raw: str) -> datetime:
    text = raw.strip()
    if text.endswith("Z"):
        text = text[:-1] + "+00:00"
    dt = datetime.fromisoformat(text)
    if dt.tzinfo is None:
        dt = dt.replace(tzinfo=timezone.utc)
    return dt.astimezone(timezone.utc)


def _is_non_app_file(path: str) -> bool:
    norm = (path or "").replace("\\", "/")
    while norm.startswith("./"):
        norm = norm[2:]
    norm = norm.lstrip("/").lower()
    if not norm:
        return False
    return (
        norm.startswith("readme")
        or norm.endswith(".md")
        or norm.startswith(".github/")
        or norm.startswith("docs/")
        or norm == "license"
    )


def has_bugfix_commits(commit_messages: Iterable[str]) -> bool:
    for msg in commit_messages:
        first_line = (msg or "").splitlines()[0].strip() if msg else ""
        if BUGFIX_RE.search(first_line) or BUGFIX_RE.search(msg or ""):
            return True
    return False


def has_feature_commits(commit_messages: Iterable[str]) -> bool:
    for msg in commit_messages:
        first_line = (msg or "").splitlines()[0].strip() if msg else ""
        if FEATURE_RE.search(first_line) or FEATURE_RE.search(msg or ""):
            return True
    return False


def _has_marker(texts: Iterable[str], marker: str) -> bool:
    target = marker.lower()
    return any(target in (t or "").lower() for t in texts)


def _normalize_compare_result(raw) -> dict:
    if isinstance(raw, dict):
        return {
            "messages": list(raw.get("messages") or []),
            "files": list(raw.get("files") or []),
            "closed_bug_issues": bool(raw.get("closed_bug_issues", False)),
        }
    return {
        "messages": list(raw or []),
        "files": [],
        "closed_bug_issues": False,
    }


def _evaluate_base_version(
    base_tuple: tuple[int, int, int],
    base_items: list[tuple[ParsedTag, dict, datetime]],
    now_utc: datetime,
    compare_fn: Callable[[str, str], object],
    open_bug_issues: list[dict],
    hold_stable: bool,
    beta_delay_hours: int,
    stable_soak_hours: int,
) -> PromotionDecision:
    base_version = f"{base_tuple[0]}.{base_tuple[1]}.{base_tuple[2]}"

    if any(p.stage == "stable" for p, _, _ in base_items):
        return PromotionDecision(False, promotion_note=f"v{base_version} 正式版已发布")

    devs = sorted([item for item in base_items if item[0].stage == "dev"], key=lambda x: (x[0].stage_num, x[2]))
    betas = sorted([item for item in base_items if item[0].stage in ("beta", "rc")], key=lambda x: (x[0].stage_num, x[2]))

    if not devs and not betas:
        return PromotionDecision(False, promotion_note=f"v{base_version} 暂无 Dev 或 Beta 版本")

    # Rule 1: Dev -> Beta after beta_delay_hours when no Beta exists yet
    if not betas and devs:
        latest_dev_tag, latest_dev_rel, latest_dev_time = devs[-1]
        if _has_marker([str(latest_dev_rel.get("body", ""))], HOLD_MARKER):
            return PromotionDecision(False, promotion_note=f"{latest_dev_tag.tag_name} 包含 {HOLD_MARKER} 标记，暂缓晋升")
        elapsed = now_utc - latest_dev_time
        if elapsed >= timedelta(hours=beta_delay_hours):
            return PromotionDecision(
                should_promote=True,
                target_tag=f"v{base_version}-beta.1",
                target_ref=latest_dev_tag.tag_name,
                target_channel="beta",
                promotion_note=f"由 {latest_dev_tag.tag_name} 自动晋升（已满 {int(elapsed.total_seconds() // 3600)} 小时）",
            )
        remaining_h = max(1, int((timedelta(hours=beta_delay_hours) - elapsed).total_seconds() // 3600))
        return PromotionDecision(False, promotion_note=f"{latest_dev_tag.tag_name} 距晋升 Beta 仍需约 {remaining_h} 小时")

    latest_beta_tag, latest_beta_rel, latest_beta_time = betas[-1]
    beta_body = str(latest_beta_rel.get("body", ""))
    if _has_marker([beta_body], HOLD_MARKER):
        return PromotionDecision(False, promotion_note=f"{latest_beta_tag.tag_name} 包含 {HOLD_MARKER} 标记，暂缓晋升")

    # Rule 2: Existing Beta + newer Dev published >= beta_delay_hours ago
    newer_devs = [d for d in devs if d[2] > latest_beta_time]
    if newer_devs:
        candidate_dev_tag, candidate_dev_rel, candidate_dev_time = newer_devs[-1]
        candidate_body = str(candidate_dev_rel.get("body", ""))
        cmp = _normalize_compare_result(compare_fn(latest_beta_tag.tag_name, candidate_dev_tag.tag_name))
        messages = cmp["messages"]
        files = cmp["files"]
        closed_bug_issues = cmp["closed_bug_issues"]
        marker_texts = messages + [candidate_body]

        # Non-app-only changes (docs, CI, markdown) do not block Beta -> Stable promotion
        if files and all(_is_non_app_file(f) for f in files):
            pass
        else:
            if _has_marker(marker_texts, HOLD_MARKER):
                return PromotionDecision(
                    False,
                    promotion_note=f"{candidate_dev_tag.tag_name} 包含 {HOLD_MARKER} 标记，暂缓晋升",
                )
            elapsed_dev = now_utc - candidate_dev_time
            if elapsed_dev < timedelta(hours=beta_delay_hours):
                remaining_h = max(1, int((timedelta(hours=beta_delay_hours) - elapsed_dev).total_seconds() // 3600))
                return PromotionDecision(
                    False,
                    promotion_note=f"检测到新开发版 {candidate_dev_tag.tag_name}，距满 {beta_delay_hours} 小时仍需约 {remaining_h} 小时",
                )
            if _has_marker(marker_texts, READY_STABLE_MARKER):
                if hold_stable:
                    return PromotionDecision(False, promotion_note="存在 hold-stable 阻塞标签，暂不自动晋升正式版")
                return PromotionDecision(
                    should_promote=True,
                    target_tag=f"v{base_version}",
                    target_ref=candidate_dev_tag.tag_name,
                    target_channel="stable",
                    promotion_note=f"{candidate_dev_tag.tag_name} 带有 {READY_STABLE_MARKER} 标记且已满 {beta_delay_hours} 小时，自动晋升正式版",
                )
            if _has_marker(marker_texts, FORCE_BETA_MARKER):
                next_beta_num = latest_beta_tag.stage_num + 1
                return PromotionDecision(
                    should_promote=True,
                    target_tag=f"v{base_version}-beta.{next_beta_num}",
                    target_ref=candidate_dev_tag.tag_name,
                    target_channel="beta",
                    promotion_note=f"{candidate_dev_tag.tag_name} 带有 {FORCE_BETA_MARKER} 标记，自动晋升为 Beta {next_beta_num}",
                )
            if has_bugfix_commits(messages) or closed_bug_issues:
                next_beta_num = latest_beta_tag.stage_num + 1
                reason = "关联关闭了 bug issue" if closed_bug_issues else "包含 bug 修复提交"
                return PromotionDecision(
                    should_promote=True,
                    target_tag=f"v{base_version}-beta.{next_beta_num}",
                    target_ref=candidate_dev_tag.tag_name,
                    target_channel="beta",
                    promotion_note=f"检测到 {latest_beta_tag.tag_name}..{candidate_dev_tag.tag_name} {reason}，自动晋升为 Beta {next_beta_num}",
                )
            if has_feature_commits(messages):
                next_beta_num = latest_beta_tag.stage_num + 1
                return PromotionDecision(
                    should_promote=True,
                    target_tag=f"v{base_version}-beta.{next_beta_num}",
                    target_ref=candidate_dev_tag.tag_name,
                    target_channel="beta",
                    promotion_note=f"检测到 {latest_beta_tag.tag_name}..{candidate_dev_tag.tag_name} 包含新功能/重构（不跳过 Beta），自动晋升为 Beta {next_beta_num}",
                )
            if hold_stable:
                return PromotionDecision(False, promotion_note="存在 hold-stable 阻塞标签，暂不自动晋升正式版")
            return PromotionDecision(
                should_promote=True,
                target_tag=f"v{base_version}",
                target_ref=candidate_dev_tag.tag_name,
                target_channel="stable",
                promotion_note=f"{candidate_dev_tag.tag_name} 相对 {latest_beta_tag.tag_name} 未包含 bug 修复或新功能且已满 {beta_delay_hours} 小时，自动晋升正式版",
            )

    # Rule 3: Existing Beta with no newer app-code Dev, soaked >= stable_soak_hours without newly opened bug issues
    elapsed_beta = now_utc - latest_beta_time
    if elapsed_beta < timedelta(hours=stable_soak_hours):
        remaining_h = max(1, int((timedelta(hours=stable_soak_hours) - elapsed_beta).total_seconds() // 3600))
        return PromotionDecision(False, promotion_note=f"{latest_beta_tag.tag_name} 观察期内，距晋升正式版仍需约 {remaining_h} 小时")

    recent_open_bugs = []
    for issue in open_bug_issues:
        if issue.get("pull_request"):
            continue
        created_raw = issue.get("created_at")
        if not created_raw:
            continue
        if parse_iso_utc(str(created_raw)) >= latest_beta_time:
            recent_open_bugs.append(issue.get("number"))

    if recent_open_bugs:
        return PromotionDecision(
            False,
            promotion_note=f"{latest_beta_tag.tag_name} 发布后存在未关闭 bug issue：{recent_open_bugs}，暂缓晋升正式版",
        )

    if hold_stable:
        return PromotionDecision(False, promotion_note="存在 hold-stable 阻塞标签，暂不自动晋升正式版")

    return PromotionDecision(
        should_promote=True,
        target_tag=f"v{base_version}",
        target_ref=latest_beta_tag.tag_name,
        target_channel="stable",
        promotion_note=f"{latest_beta_tag.tag_name} 静默满 {int(elapsed_beta.total_seconds() // 3600)} 小时且无新增 bug 修复/未关闭 bug issue，自动晋升正式版",
    )


def decide_promotion(
    releases: list[dict],
    now_utc: datetime,
    compare_fn: Callable[[str, str], object],
    open_bug_issues: list[dict],
    hold_stable: bool = False,
    beta_delay_hours: int = 24,
    stable_soak_hours: int = 24,
    max_bases_to_scan: int = 3,
) -> PromotionDecision:
    if now_utc.tzinfo is None:
        now_utc = now_utc.replace(tzinfo=timezone.utc)
    else:
        now_utc = now_utc.astimezone(timezone.utc)

    parsed_releases: list[tuple[ParsedTag, dict, datetime]] = []
    for rel in releases:
        if rel.get("draft"):
            continue
        parsed = parse_tag(str(rel.get("tag_name", "")))
        if not parsed:
            continue
        published_raw = rel.get("published_at") or rel.get("created_at")
        if not published_raw:
            continue
        parsed_releases.append((parsed, rel, parse_iso_utc(str(published_raw))))

    if not parsed_releases:
        return PromotionDecision(False, promotion_note="未找到可识别的 Release")

    by_base: dict[tuple[int, int, int], list[tuple[ParsedTag, dict, datetime]]] = {}
    for item in parsed_releases:
        by_base.setdefault(item[0].base_tuple, []).append(item)

    # Scan up to the latest N unreleased base versions (oldest first so older Betas are never forgotten)
    unreleased_bases = [
        b for b, items in by_base.items()
        if not any(p.stage == "stable" for p, _, _ in items)
    ]
    if not unreleased_bases:
        highest = max(by_base.keys())
        return PromotionDecision(False, promotion_note=f"v{highest[0]}.{highest[1]}.{highest[2]} 正式版已发布")

    candidates = sorted(sorted(unreleased_bases, reverse=True)[:max_bases_to_scan])
    notes: list[str] = []
    for base_tuple in candidates:
        decision = _evaluate_base_version(
            base_tuple=base_tuple,
            base_items=by_base[base_tuple],
            now_utc=now_utc,
            compare_fn=compare_fn,
            open_bug_issues=open_bug_issues,
            hold_stable=hold_stable,
            beta_delay_hours=beta_delay_hours,
            stable_soak_hours=stable_soak_hours,
        )
        if decision.should_promote:
            return decision
        if decision.promotion_note:
            notes.append(decision.promotion_note)

    return PromotionDecision(False, promotion_note="；".join(notes) if notes else "暂无可晋升版本")


def _github_get_json(url: str, token: str):
    req = urllib.request.Request(
        url,
        headers={
            "Accept": "application/vnd.github+json",
            "Authorization": f"Bearer {token}",
            "X-GitHub-Api-Version": "2022-11-28",
            "User-Agent": "FluentLyric-ChannelPromote",
        },
    )
    with urllib.request.urlopen(req, timeout=30) as resp:
        return json.loads(resp.read().decode("utf-8"))


def _write_outputs(decision: PromotionDecision) -> None:
    output_path = os.environ.get("GITHUB_OUTPUT", "")
    lines = [
        f"should_promote={'true' if decision.should_promote else 'false'}",
        f"target_tag={decision.target_tag}",
        f"target_ref={decision.target_ref}",
        f"target_channel={decision.target_channel}",
        f"promotion_note={decision.promotion_note}",
    ]
    print("\n".join(lines))
    if output_path:
        with open(output_path, "a", encoding="utf-8") as fh:
            for line in lines:
                fh.write(line + "\n")


def main() -> int:
    repo = os.environ.get("GITHUB_REPOSITORY", "").strip()
    token = os.environ.get("GITHUB_TOKEN", "").strip()
    if not repo or not token:
        print("ERROR: GITHUB_REPOSITORY and GITHUB_TOKEN are required.", file=sys.stderr)
        return 1

    releases = _github_get_json(f"https://api.github.com/repos/{repo}/releases?per_page=50", token)
    open_bugs = _github_get_json(
        f"https://api.github.com/repos/{repo}/issues?state=open&labels=bug&per_page=50",
        token,
    )
    hold_issues = _github_get_json(
        f"https://api.github.com/repos/{repo}/issues?state=open&labels=hold-stable&per_page=10",
        token,
    )
    hold_stable = any(not i.get("pull_request") for i in hold_issues)

    def compare_commits(base_ref: str, head_ref: str) -> dict:
        b = urllib.parse.quote(base_ref, safe="")
        h = urllib.parse.quote(head_ref, safe="")
        try:
            data = _github_get_json(f"https://api.github.com/repos/{repo}/compare/{b}...{h}", token)
            messages = [c.get("commit", {}).get("message", "") for c in data.get("commits", [])]
            files = [f.get("filename", "") for f in data.get("files", []) if f.get("filename")]
            closed_bug_issues = False
            referenced_numbers: set[int] = set()
            for msg in messages:
                for match in ISSUE_REF_RE.finditer(msg or ""):
                    referenced_numbers.add(int(match.group(1)))
            for num in sorted(referenced_numbers)[:10]:
                try:
                    issue = _github_get_json(f"https://api.github.com/repos/{repo}/issues/{num}", token)
                    labels = [str(lb.get("name", "")).lower() for lb in issue.get("labels", [])]
                    if "bug" in labels:
                        closed_bug_issues = True
                        break
                except urllib.error.HTTPError:
                    continue
            return {
                "messages": messages,
                "files": files,
                "closed_bug_issues": closed_bug_issues,
            }
        except urllib.error.HTTPError as exc:
            print(f"WARN: compare {base_ref}...{head_ref} failed: {exc}", file=sys.stderr)
            return {"messages": [], "files": [], "closed_bug_issues": False}

    decision = decide_promotion(
        releases=releases,
        now_utc=datetime.now(timezone.utc),
        compare_fn=compare_commits,
        open_bug_issues=open_bugs,
        hold_stable=hold_stable,
        beta_delay_hours=int(os.environ.get("BETA_DELAY_HOURS", "24")),
        stable_soak_hours=int(os.environ.get("STABLE_SOAK_HOURS", "24")),
    )
    _write_outputs(decision)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
