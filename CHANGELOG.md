# Changelog

All notable changes to Upsolve. Versions follow `versionName` in `app/build.gradle`.

## [Unreleased]

### Added
- **Learn tab**: bite-size lessons per topic (Two Pointers, Binary Search, Prefix Sums to start), 12 steps each. Idea cards, then quick checks: multiple choice, fill the blank, put the code in order, match the pairs and type the answer. Wrong answers come back at the end of the lesson.
- **Watch it run**: animated array traces where pointers (l, r, mid…) glide between cells step by step.
- Sound effects generated in code (correct, wrong, combo, stars, lesson done) with a mute button, and read-aloud for idea cards.
- Combo counter, confetti, shake and pop feedback, and a result screen where stars pop in and XP counts up.
- XP, a 20 XP daily goal, a learning streak and up to 3 stars per lesson. Each unit links to real unsolved problems with the same tag.
- Lessons are JSON in `content/learn`, so new lessons need no Java.
- Six more units: Sliding Window, BFS and DFS, Dynamic Programming, Greedy, Bitmasks and Modular Arithmetic, in three tracks.
- **Unlock path**: each track is a winding road of units. A unit opens when the one before it is finished.
- **Tag radar** on Stats: your 8 most-tried tags as a spider chart, with one-tap drills of unsolved problems near your level for the weakest three.
- **Badges**: 21 badges for solving, streaks, contests, friends and lessons, with a pop-up when you earn one.
- **Head to head** on Stats: you against a friend on rating, peak, solves this week and active days, plus a 7-day chart.
- **Recent ACs** on Stats: your latest accepted problems, with every one grouped by day under See all.
- Widget: a lesson XP ring that opens Learn, and a countdown to the next contest.
- A third, deeper lesson in every unit (9 new lessons): merge and three sum, lower_bound, difference arrays and 2D sums, windows with counts, many-source BFS and topological order, LCS and edit distance, heaps and swap proofs, DP over subsets, gcd and the sieve.
- **Tap to pick** questions: tap every cell that fits, then see right picks in green, wrong ones in red and missed ones outlined.
- **Hints** on harder questions: a Hint pill that opens into a nudge without giving the answer away.

### Changed
- Icons instead of emoji everywhere: badges, card headings, lesson controls, feedback, locks, ticks, stars and the widget pills.

### Fixed
- The typed-answer box in lessons now opens the keyboard, reopens it when tapped, and stays above the keyboard.

## [3.1] - 2026-11-17

### Added
- **LeetCode problem sheet**: the ✦ button opens AI Hints and Explain, using the LeetCode statement.
- **Pattern tracks** for LeetCode: 16 patterns with tiered goals (15 → 40 → 100 → 200 → 400) and a next-problems list from Easy to Hard.
- **Weekly coach on LeetCode**, using Easy/Medium/Hard counts and per-tag solves.
- **Trick cards**: flashcards from the third hint, the Explain "key trick" and your notes, with Leitner-box spacing.
- **Widget redesign**: progress ring, streak pill, next problem to solve again, cards due. Always dark.
- Explain now ends with the one key idea to remember.

### Removed
- The AI **Debug** tab. Open models weren't reliable enough at finding real bugs.

### Fixed
- LeetCode tag renames ("Graph Theory", "Union-Find") that left some tracks at 0.

## [3.0] - 2026-11-17

### Added
- Renamed the app from CF Daily to **Upsolve**.
- **AI coach** on Groq's free API: Hints, Debug, Explain and the weekly coach. Bring your own key.
- **Solve again from memory**: solved problems come back after about 2 and 6 weeks.
- **My template**: your own header on top of every generated template.

### Fixed
- Dark-mode contrast on pastel cards.

## [2.1] - 2026-11-17

### Added
- **C++ templates** for Codeforces, with the input already read, checked against the sample input.

## [2.0]

- Codeforces and LeetCode modes, daily picks, contests with reminders, problem search, stats, friends leaderboard, widget.
