# For the owner: how to use a cheaper AI, and how to check it

## Give it a task

Open the AI in this folder and write only this, with the number changed:

> Read AGENTS.md. Then do Task 1 of docs/plan.md, and nothing else. Stop when it is done and show me the output of ./check.sh.

**Start a new chat for each task.** It is cheaper, and the AI makes fewer mistakes.

## Check each task (2 minutes)

1. Run `./check.sh` **yourself**. It must end with `ALL GOOD`. Do not trust the AI's copy.
2. Run this. It must print nothing:
   `git diff --stat handoff -- check.sh AGENTS.md docs app/src/test/resources/answer-key.json`
3. The number of tests must go up, never down.
4. For recipe tasks: the line `ANSWER KEY: 87 of 252 right` must reach the number in the task.
5. At a **GATE**, try it on your phone. The gate says what to press.

## When it goes wrong

| You see | Do |
|---|---|
| `NOT GOOD` | Paste the output, and write: "Fix the code, not the test." |
| The same error 3 times | New chat with a stronger AI, for this one task |
| It changed a protected file | `git checkout handoff -- <that file>`, then `NOT GOOD` as above |
| It built something that is not in the task | `git reset --hard <last good commit>`, and a new chat |

## Which AI for what

| Tasks | AI |
|---|---|
| Most of them | The cheaper one |
| Marked **HARD** (2, 9, 10, 16, 23) | A middle one saves you time |
| The look (before Task 11), and a review at each GATE | A strong one |

Review request for a strong AI at a gate:

> Read AGENTS.md, docs/design.md and docs/plan.md up to this gate. Review the changes since the last gate. Look for: lost user files, work that dies in the background, silent errors, tests that prove nothing, and code that is there twice. Report only, change nothing.
