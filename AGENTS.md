# Rules for the AI that builds FMX for Android

You build the whole app, from Task 1 to Task 25 of `docs/plan.md`. Read this file first, and again before **every** task. Then read only that task.

**The owner's skill `android-app` is used too,** for how code, screens, tests and files are made. The questions of its Step 1 are answered in `docs/design.md`, which stands for its `PLAN.md`: do not ask them again. Where the skill and this folder differ, **this folder wins** (Android 10, GPL-3.0, `check.sh`, the task order).

## How to work

1. **One task at a time, in order.** When it is done, go on with the next by yourself. Never start one while the last is not `ALL GOOD` and committed.
2. **Test first.** Write the test, see it fail, write the code, see it pass.
3. **Done means `./check.sh` prints `ALL GOOD`.** Put its last lines in `REPORT.md`. Never say "should work".
4. **Do only what the task says.** No extra features, no new library, no renaming of names in the plan.
5. **Stuck after 3 tries, or the plan is wrong?** Write it in `REPORT.md` under "Open": what you tried and the exact error. Go on with tasks that do not need it. Never hide it, and never work around it silently. Where the plan says STOP, do the same.
6. Commit at the end of each task with the message in the task. Never push, publish, or create a repository unless the owner asks.

7. **At a GATE do not wait.** Run what an emulator can do, send the owner the test app and the list of the gate, write in `REPORT.md` what only a phone can show, and go on. Bad news from the owner's phone comes before any other work.
8. **Two questions only the owner answers:** the look (Step 2 of the skill, before Task 11: three icons, three looks, and Settings, then write `LOOK.md`), and the application id and version in Task 25.

## `REPORT.md`

Another AI checks everything at the end, and starts here. Add to it after each task, true and short:

| Task | Commit | Tests | Answer key | Not done, or done in another way than the plan |
|---|---|---|---|---|

Below it: **Open** (what does not work), **Only a phone can show** (what was never tried on a real phone), **Added** (each library, permission or file that is not in the plan, and why).

## Never do this

- Never change `answer-key.json`, `check.sh`, `AGENTS.md` or anything in `docs/`. If a test against the answer key fails, **your code is wrong**, not the key.
- Never delete a test, switch it off, or make it easier so that it passes.
- Never invent an FFmpeg flag. Every flag comes from the Rust source or from the plan.
- Never copy the arguments out of the answer key into the app. Port the Rust function that makes them.
- Never catch an error and stay silent. `CancellationException` is always thrown on.
- Never change or delete a file that belongs to the user.
- Never call `YoutubeDL.updateYoutubeDL` or download any program.

## The Rust source

The PC app is the reference. Get it once, next to this folder, and only read it:

`git clone https://github.com/sudo-py-dev/fmx ../fmx-pc && git -C ../fmx-pc checkout ea90faa`

See one case of the answer key (do not open the whole file, it is 300 KB):

`python3 -c "import json;print(json.dumps(next(c for c in json.load(open('app/src/test/resources/answer-key.json'))['recipes'] if c['name']=='Trim fast'),indent=1))"`

## Rust to Kotlin: what goes wrong

| Rust | Kotlin |
|---|---|
| `format!("{x:.3}")` | `fixed(x, 3)` from Task 4. Never `"%.3f".format(x)`: it uses the phone's language (`1,5`) and rounds another way |
| `f32` | `Float`. `f64::from(x)` is `x.toDouble()`. Do not calculate with `Double` where Rust uses `f32` |
| `format!("{x}")` of `40.0` | gives `40`, but Kotlin gives `40.0` |
| `x as u32` | cuts off the decimals, and a negative number becomes 0 |
| `u32` minus with `saturating_sub` | `(a - b).coerceAtLeast(0)` |
| `u64` with `wrapping_mul` | `ULong` |
| `to_ascii_lowercase` | `lowercase(Locale.ROOT)` |

## Code

- Kotlin and Compose. Package `app.fmx`. Files under 200 lines (300 is the limit), one job each.
- `tools`, `recipes`, `download/DownloadArgs.kt`: no Android import. They are tested without a phone.
- The thread, the clock and folders are passed in. Never `Dispatchers.IO` or the current time inside logic.
- `val`, not `var`. No `!!`. An exception has a `// why:` comment.
- All text in `strings.xml`. Start and end, never left and right. No em dashes in text people see.
- Libraries only from `google()` and `mavenCentral()`, only the ones in the plan.
- Search before you write a helper. The same code twice is a mistake.
