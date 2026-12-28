# Rules for the AI that builds FMX for Android

Read this file at the start of **every** task. Then read your task in `docs/plan.md`, and only that one.

## How to work

1. **One task at a time.** Do the steps in order. Stop when the task is done, and wait for the owner.
2. **Test first.** Write the test, see it fail, write the code, see it pass.
3. **Done means `./check.sh` prints `ALL GOOD`.** Paste its whole output in your answer. Never say "should work".
4. **Do only what the task says.** No extra features, no new library, no renaming of names in the plan.
5. **Stuck after 3 tries, or the plan is wrong?** STOP. Say what you tried, the exact error, and one question. Do not work around it.
6. Commit at the end of each task with the message in the task. Never push, publish, or create a repository unless the owner asks.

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
