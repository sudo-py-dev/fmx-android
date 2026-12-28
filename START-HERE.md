# For the owner

## 1. Give it to the other AI

Open the AI in this folder, with your `android-app` skill, and write:

> Read AGENTS.md and use the android-app skill. Build the whole app in docs/plan.md, Task 1 to 25, in order. Do not wait for me between tasks. Keep REPORT.md true. Ask me only for the look, and for the app id at the end.

The chat got too long or stopped? Open a new one:

> Read AGENTS.md and REPORT.md. Go on with the next task of docs/plan.md.

## 2. One thing worth 5 minutes of yours

After Task 3 you get a small test app. **Try it on your phone then, not at the end.** It shows if FFmpeg and downloads really work on a phone, and everything else is built on that.

## 3. Bring it back for the check

Put the finished project in its own GitHub repository, open Claude with it, and write:

> Check this app. Read REPORT.md, AGENTS.md, docs/design.md and docs/plan.md. The tag `handoff` is where it started. Trust nothing in the report without proof.

**What is checked:**

1. The protected files are the same as in the original zip, and `./check.sh` ends with `ALL GOOD`, run again from zero
2. `ANSWER KEY: 252 of 252 right`, and all 25 download commands, by a real port and not by copying the key
3. Every step of the 25 tasks is really in the code, and every test proves something
4. Lost files, work that dies in the background, silent errors, permissions, what leaves the phone
5. Every screen: light, dark, Hebrew, small, large text
6. What is left in "Open" and "Only a phone can show"

Keep the original zip: it proves that the answer key was not changed.
