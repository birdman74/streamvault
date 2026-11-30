# StreamVault - Project Status

> This file is the source of truth for project health and progress at a glance.
> Updated by Brian (infrastructure/review), PO persona (epics/stories), Dev persona (implementation), and Test persona (verification).
> **Updated as part of every meaningful commit - do not let this file fall behind.**
>
> This file is a dashboard, not a log. Detailed phase-by-phase narrative, regression
> analysis, deviations, and design discussion for a story belong in that story's own
> log file at `docs/specs/status/story-XXX-log.md`. STATUS.md gets a one-line status
> per story only, with a link to the log for anyone who wants the full trace.

---

## Health Indicator

### Rules
To compute current health, use `Last Updated` date and `Blocked Items` section below:

| Status | Condition |
|---|---|
| 🟢 Green | Last Updated within 3 days AND no blocked items |
| 🟡 Yellow | Last Updated 4-7 days ago OR any blocked items with a plan to unblock |
| 🔴 Red | Last Updated 7+ days ago OR blocked with no plan to unblock |

### Last Updated
2026-11-30 (Dev)

### Current Phase
Application Development - User Authentication epic complete and merged (STORY-001, STORY-002).
Autonomous Agentic Workflow epic complete (STORY-003, STORY-004). Personal Streaming Library epic
defined by PO: STORY-005 through STORY-019 spec'ed and queued for Test and Dev. STORY-009 merged.
STORY-010 Test APPROVED on PR #32, awaiting Brian review. STORY-011 Phase 2 implementation
complete, PR opened.

---

## Infrastructure Tasks

### EC2 / Docker
- [x] EC2 instance created (`streamvault-server`, t3.micro, Ubuntu 24.04, 20GB gp3)
- [x] Elastic IP assigned (`54.166.127.211`)
- [x] Security group configured (SSH/My IP, HTTP/HTTPS public)
- [x] Docker installed on EC2 (v29.6.2)
- [x] Docker Compose installed on EC2 (v5.3.1)
- [x] AWS Budget alarm configured
- [x] Swap file added to EC2 (2GB, persistent via /etc/fstab)
- [x] `restart: unless-stopped` added to all compose services
- [x] PostgreSQL container stable on EC2
- [x] LiteLLM deferred from EC2 (t3.micro memory constraint - revisit when upgrading instance for production demo)
- [x] Caddy reverse proxy added to compose and responding on port 80/443
- [x] Split docker-compose.yml (local dev) and docker-compose.prod.yml (EC2)
- [ ] Domain name pointed at Elastic IP

### Local Dev Environment
- [x] Ollama deferred - AMD RX 7600 XT lacks DirectML support in Ollama Docker image on WSL2/Windows; CPU-only inference not performant enough to justify inclusion. Will revisit if Claude Pro API costs become a concern during development.
- [x] Local LiteLLM deferred alongside Ollama - will revisit when Ollama is unblocked or an alternative local inference path is identified.
- [x] MongoDB Atlas M0 free tier created
- [x] MongoDB Atlas connection string added to .env (local + EC2)

### CI/CD
- [x] GitHub Actions workflow: build on push to main

### Agentic Workflow Infrastructure
- [x] Persona images built (`claude-base-img`, `claude-po-img`, `claude-dev-img` for Dev and Test)
- [x] PO, Dev and Test persona containers configured (interactive `streamvault-<persona>.sh`, automated `streamvault-<persona>-auto.sh`)
- [x] Shared GitHub deploy key generated and registered
- [x] Per-persona Git identity configured
- [x] CLAUDE.md files in place (project root + all 3 personas)
- [x] Self-hosted GitHub Actions runner launching personas automatically
- [x] Story queue on GitHub Issues with prerequisite-based `blocked` labels and project board sync
- [x] Persona outcome verification and `needs-brian` escalation (ADR-003); Test verdict comments trigger Dev fixes (ADR-004)
- [x] Pipeline core: `scripts/transition.sh`, reusable `persona-run.yml`, six `pipeline-*.yml` adapters, all knobs in `.github/pipeline-config.env`, direct persona loops (ADR-005)

---

## Application Milestones

- [x] First epic defined by PO (user authentication)
- [x] First story implemented by Dev
- [x] First story verified by Test
- [ ] First AI-powered feature end-to-end (LiteLLM + Ollama)
- [ ] Demoable to an interviewer
- [ ] AWS Bedrock production path confirmed

---

## Epics & Stories

### Epic: User Authentication
Spec: `docs/specs/epic-user-authentication.md` - READY FOR DEV (all open questions resolved by Brian 2026-08-11)

- [x] STORY-001: Email/Password Registration and Login (`docs/specs/story-001-email-password-auth.md`) - merged to main 2026-08-15
- [x] STORY-002: Google OAuth2 Sign-In (`docs/specs/story-002-google-oauth.md`) - merged to main 2026-08-30

Deferred work parked in `docs/specs/backlog.md`: Account Settings, Password Reset & Email Verification, server-side JWT revocation, Google/email account linking.

### Epic: Autonomous Agentic Workflow
Spec: `docs/specs/epic-autonomous-agentic-workflow.md` - READY (assignee: Brian, both stories are infrastructure changes to the persona containers themselves, not Dev persona work)

- [x] STORY-003: Local Build & Test Tooling in Dev and Test Containers (`docs/specs/story-003-dev-test-build-tooling.md`) - tackled first
- [x] STORY-004: GitHub PR Automation for Dev and Test Personas (`docs/specs/story-004-github-pr-automation.md`) - depends on STORY-003

Deferred work parked in `docs/specs/backlog.md`: Testcontainers/Docker-in-Docker for Test persona, GitHub App-based auth.

### Epic: Personal Streaming Library
Spec: `docs/specs/epic-personal-library.md` - awaiting Brian review before the queue picks up STORY-005

- [x] STORY-005: Account Settings for Rating Type Preference (`docs/specs/story-005-account-settings-rating-type.md`) - Completed - Full trace: `docs/specs/status/story-005-log.md`
- [x] STORY-006: TMDB Search and Browse (`docs/specs/story-006-tmdb-search-browse.md`) - Completed - Full trace: `docs/specs/status/story-006-log.md`
- [x] STORY-007: Add Movie from TMDB to Library (`docs/specs/story-007-add-movie-from-tmdb.md`) - prereq STORY-006 - Completed - Full trace: `docs/specs/status/story-007-log.md`
- [x] STORY-008: Add TV Series from TMDB to Library (`docs/specs/story-008-add-series-from-tmdb.md`) - prereq STORY-006 - Completed - Full trace: `docs/specs/status/story-008-log.md`
- [x] STORY-009: View and Filter My Library (`docs/specs/story-009-view-filter-library.md`) - prereq STORY-007, STORY-008 - Completed - Full trace: `docs/specs/status/story-009-log.md`
- [ ] STORY-010: Set Movie Watch Status (`docs/specs/story-010-set-movie-watch-status.md`) - prereq STORY-007 - Completed - Full trace: `docs/specs/status/story-010-log.md`
- [ ] STORY-011: Remove Item from Library (`docs/specs/story-011-remove-library-item.md`) - prereq STORY-007, STORY-008 - Phase 2 implementation complete, PR opened, awaiting Test verification - Full trace: `docs/specs/status/story-011-log.md`
- [ ] STORY-012: Series Progress by Episode with Season and Series Roll-Up (`docs/specs/story-012-series-episode-status-rollup.md`) - prereq STORY-008
- [ ] STORY-013: Set and Clear Watch Dates Across Series Levels (`docs/specs/story-013-watch-dates.md`) - prereq STORY-010, STORY-012
- [ ] STORY-014: Notes and Review per Library Item (`docs/specs/story-014-notes-review.md`) - prereq STORY-007, STORY-008
- [ ] STORY-015: Personal Rating per Library Item (`docs/specs/story-015-personal-rating.md`) - prereq STORY-005, STORY-007, STORY-008
- [ ] STORY-016: Streaming Source per Library Item from a Predefined List (`docs/specs/story-016-streaming-source-predefined.md`) - prereq STORY-007, STORY-008, STORY-009
- [ ] STORY-017: Custom Streaming Source Entries (`docs/specs/story-017-custom-streaming-source.md`) - prereq STORY-016
- [ ] STORY-018: Refresh a Series from TMDB to Pick Up New Seasons and Episodes (`docs/specs/story-018-refresh-series-from-tmdb.md`) - prereq STORY-008, STORY-012
- [ ] STORY-019: Bypass Removal Confirmation Preference (`docs/specs/story-019-bypass-removal-confirmation.md`) - prereq STORY-011

Deferred work parked in `docs/specs/backlog.md`: grouping and collections (own future epic, unlocks group-level watch date clearing), per-season/per-episode notes and ratings, custom metadata and tags (MongoDB entry point), scheduled background series sync, broader Account Settings epic.

---

## Blocked Items

None.

---

## Stack Reference

| Layer | Technology |
|---|---|
| Backend | Java 25, Spring Boot 3.5.16 |
| Frontend | Next.js 14+, TypeScript |
| Relational DB | PostgreSQL |
| Document DB | MongoDB Atlas (M0 free tier) |
| Infrastructure | AWS EC2 t3.micro, Docker, Docker Compose, Caddy |
| Specs | Written by the PO persona (Claude Code) in `docs/specs/` |
| Deferred | Spring AI, LiteLLM, Ollama, AWS Bedrock, Tailscale (see [backlog](docs/specs/backlog.md#ai-and-infrastructure-tooling)) |

---

## Key References

| Resource | Detail |
|---|---|
| GitHub Repo | https://github.com/birdman74/streamvault |
| EC2 Elastic IP | 54.166.127.211 |
| SSH Key | C:\Users\brian\.ssh\streamvault-key.pem |
| EC2 User | ubuntu |
| License | All Rights Reserved |

---

## Architecture Decisions

| Decision | Rationale |
|---|---|
| Dual-store (PostgreSQL + MongoDB) | PostgreSQL for structured relational data (users, watch history); MongoDB for flexible media metadata where schema varies significantly (home movies vs TMDB entries) |
| LiteLLM as AI gateway | Provider-agnostic routing so application code never changes when switching between Ollama (free local dev) and AWS Bedrock (production demos) |
| LiteLLM deferred from EC2 | t3.micro has 1GB RAM; LiteLLM consumed ~500MB leaving insufficient headroom for Spring Boot. Will revisit on instance upgrade. |
| Spring AI over direct SDK | First-class Java abstraction for AI that enterprise Java shops are adopting; demonstrates modern Java AI integration patterns |
| Three persona images, behavior from CLAUDE.md | `claude-base-img` (Claude Code + git), `claude-po-img` (+ gh), `claude-dev-img` (+ Java 25, Maven, gh; shared by Dev and Test). Behavior is driven entirely by each persona's CLAUDE.md |
| All Rights Reserved license | Portfolio repo must be publicly visible for recruiters while protecting original work |
| Ollama deferred (local) | AMD RX 7600 XT GPU passthrough to Docker on WSL2/Windows uses DirectML which Ollama does not support. CPU-only inference is too slow for practical use. LiteLLM will route to Claude API during development and AWS Bedrock for production demos. Will revisit if Claude Pro quota or API costs become a concern. |
| Pipeline rules in one script, knobs in one file (ADR-005) | Every hand-off rule lives in `scripts/transition.sh` and runs from main via the reusable `persona-run.yml`; every limit, timeout and account name lives in `.github/pipeline-config.env`. Personas settle disagreements directly within round limits; Brian is escalated to only past a limit (2026-11-24) |
| STATUS.md is a dashboard, not a log | Story-by-story phase narrative, regression analysis, and deviation notes moved to per-story log files under `docs/specs/status/`, so STATUS.md stays a fast, current at-a-glance view while the detailed trace Brian relies on for PR review is preserved and scoped to one story at a time (2026-09-10) |