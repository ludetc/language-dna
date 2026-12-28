# Language Learning App — Learning & Mastery Logic

## 1. Purpose

The app should distinguish between:

1. **Short-term session performance** — how well the learner is doing with a sentence right now.
2. **Learning progress** — whether the learner is becoming consistently better at the sentence.
3. **Long-term mastery** — whether the learner can still understand the sentence after time has passed.

A sentence should **not be considered mastered simply because the learner gets it right many times in one session**.

The system should reward repeated success across different sessions and progressively longer periods of time.

---

# 2. Sentence Status

Every sentence should have a learning status.

Suggested statuses:

- **New** — never tested.
- **Learning** — being actively learned but not yet reliable.
- **Familiar** — usually understood, but not yet proven over time.
- **Consolidating** — successfully recalled across multiple sessions.
- **Mastered** — consistently recalled after increasingly long gaps.

The status should be based on the learner's history, not just their most recent score.

---

# 3. Track Performance at the Sentence Level

For every sentence, the app should remember at least:

- Number of total attempts
- Number of correct answers
- Number of incorrect answers
- Recent performance
- Performance in previous sessions
- Number of separate sessions in which the sentence was successfully recalled
- Time since the sentence was last tested
- Longest successful gap between tests
- Current learning/mastery level
- Whether the sentence has recently been forgotten

The app should **not rely on a single overall win/loss ratio**.

For example:

> Sentence A: 9 correct / 10 attempts, all today

should be considered less learned than:

> Sentence B: 7 correct / 8 attempts, across 5 different days

even though Sentence A has the better ratio.

---

# 4. Session Performance

Each study session should have its own performance score.

For example:

> Session 1: 8/10  
> Session 2: 7/8  
> Session 3: 9/10

The system should retain these results separately.

A strong session should improve a sentence's learning status, but **repeated success within the same session should have diminishing value**.

For example, getting the same sentence correct 8 times in a row during one session should not make it equivalent to successfully recalling it on 8 different days.

---

# 5. Avoid Inflated Ratios

The app should avoid presenting a misleadingly high success ratio when the learner has only studied a small number of sentences.

For example, if today the learner studies 5 sentences and gets all 5 correct, the app should not conclude:

> "You know these sentences 100%."

Instead, it should communicate something more like:

> "Great session — 5/5 correct. Keep reviewing these over time to confirm mastery."

The overall learning score should therefore take into account:

- Number of attempts
- Number of separate sessions
- Number of separate days
- Time between successful reviews
- Recent failures
- The number of sentences being evaluated

---

# 6. Spaced Mastery

A sentence should progressively require successful recall after longer periods.

A simplified progression could be:

**Stage 1 — Initial learning**

Successful recall within the same session.

↓

**Stage 2 — Short-term retention**

Successful recall in a later session, ideally on another day.

↓

**Stage 3 — Consolidation**

Successful recall after several days.

↓

**Stage 4 — Long-term retention**

Successful recall after one or two weeks.

↓

**Stage 5 — Mastered**

Successful recall after increasingly long intervals.

The exact intervals should be adjustable, but the principle is:

> **The longer the learner can successfully go without seeing the sentence, the stronger the evidence that it is actually mastered.**

---

# 7. Incorrect Answers Should Matter

A thumbs-down should have substantially more significance than simply reducing the overall win/loss percentage.

If a sentence has previously been considered familiar but the learner gets it wrong after a two-week gap, that is important information.

The system should:

- Record the failure.
- Reduce confidence in the sentence.
- Bring the sentence back into more frequent review.
- Avoid completely resetting all previous progress.
- Treat the failure as evidence that the previous mastery level was too high.

For example:

> Mastered → forgotten → review → successful → rebuilding

rather than:

> Mastered → forgotten → New

This preserves the learner's history while recognizing that the sentence needs reinforcement.

---

# 8. Recent Performance vs. Long-Term Knowledge

The system should maintain both:

### Recent confidence

"How well is the learner doing with this sentence lately?"

and

### Long-term confidence

"How reliably has the learner demonstrated knowledge of this sentence over time?"

These should not be identical.

For example:

A learner could get:

> 10/10 today

but have:

> 2 previous failures over the past month.

The sentence should therefore have high **recent confidence** but only moderate **long-term mastery**.

Conversely, a sentence that has been successfully recalled over several weeks should remain relatively strong even if the learner makes one mistake.

---

# 9. Focus Mode

The app should have a separate **Focus Mode** designed for intensive practice of a small number of sentences.

This mode should deliberately behave differently from normal review.

### Starting Focus Mode

Begin with a small group, for example:

> 3–5 sentences.

The learner practices these repeatedly.

The app should identify which sentences are being learned successfully and which are struggling.

### Expansion

As the learner demonstrates success, gradually introduce additional sentences.

For example:

> Start with 4 sentences  
> ↓  
> Learner performs well  
> ↓  
> Add 2 more  
> ↓  
> Learner performs well  
> ↓  
> Add 2 more  
> ↓  
> Continue

The number of sentences should expand gradually rather than dumping a large collection on the learner.

---

# 10. Focus Mode Should Prioritize Weak Sentences

Within a Focus Mode session, sentences should not be shown equally.

The system should favor:

1. Sentences recently answered incorrectly.
2. Sentences with inconsistent performance.
3. Sentences that have only recently been introduced.
4. Sentences that are beginning to become reliable.
5. Strong sentences less frequently.

For example, if the learner has:

- Sentence A: 5/5
- Sentence B: 5/5
- Sentence C: 2/5

the session should spend considerably more time on Sentence C.

---

# 11. Do Not Let Repetition Create False Mastery

Repeated exposure during one session should have diminishing returns.

For example:

> Correct #1 → significant evidence  
> Correct #2 → useful  
> Correct #3 → useful but less significant  
> Correct #4–10 → increasingly little evidence of long-term mastery

This prevents the learner from "gaming" the system simply by repeatedly answering the same sentence until it becomes familiar.

The app should distinguish:

> **"I recognize this because I just saw it 30 seconds ago."**

from:

> **"I remembered this even though I hadn't seen it for two weeks."**

The second is much stronger evidence of learning.

---

# 12. Returning to Focus Mode

When the learner returns to Focus Mode in a later session, the app should remember the previous session.

However, it should **not assume that yesterday's performance is still completely valid**.

For example:

### Previous session

- Sentence A: 5/5
- Sentence B: 4/5
- Sentence C: 2/5
- Sentence D: 5/5

Next session:

Start with a mixture of:

- Some sentences from the previous session.
- Extra emphasis on weaker sentences.
- A small number of stronger sentences to verify retention.
- Potentially a few new sentences.

This creates a balance between:

> **continuing where the learner left off**

and

> **testing whether they actually remember it.**

---

# 13. Forgetting Between Sessions

The system should assume some forgetting occurs between sessions.

The amount of forgetting should depend on the time elapsed.

For example:

- Later the same day → very little assumed forgetting.
- Next day → some forgetting.
- Several days later → more uncertainty.
- Several weeks later → substantially less confidence unless the sentence has been repeatedly demonstrated.

However, forgetting should be **gradual rather than binary**.

A sentence that was nearly mastered should not suddenly become "unknown" because the learner did not see it for a week.

---

# 14. Mastery Criteria

A sentence should only reach **Mastered** when there is sufficient evidence of long-term retention.

Mastery should require some combination of:

- Successful answers across multiple sessions.
- Successful answers across multiple days.
- Increasing intervals between successful reviews.
- A sufficiently high long-term success rate.
- No recent pattern of repeated failures.

For example, a possible conceptual progression is:

> First successful session  
> → Learning

> Successful on another day  
> → Familiar

> Successful after several days  
> → Consolidating

> Successful after 1–2 weeks  
> → Strong

> Successful repeatedly after long gaps  
> → Mastered

The exact number of sessions and intervals should be configurable rather than hard-coded into the user experience.

---

# 15. Mastery Should Be Sentence-Specific

Mastery should be calculated independently for every sentence.

Do not assume:

> "The learner knows this grammar pattern, therefore they know all sentences using it."

Instead:

> "The learner has demonstrated reliable knowledge of this particular sentence."

Future versions of the app could potentially generalize from individual sentences to vocabulary, grammar structures, or concepts, but the initial system should keep mastery sentence-specific.

---

# 16. Overall Progress

The app should provide an overall learning picture without allowing a small number of recently practiced sentences to dominate it.

Useful categories could be:

- **New**
- **Learning**
- **Familiar**
- **Consolidating**
- **Mastered**

Overall progress should primarily reflect the number of sentences that have reached each stage.

For example:

> 100 total sentences  
> 20 new  
> 25 learning  
> 20 familiar  
> 15 consolidating  
> 20 mastered

This is more meaningful than simply saying:

> 87% correct.

The win/loss ratio should still be available as a **performance metric**, but it should not be treated as the primary measure of mastery.

---

# 17. Important Design Principle

The entire system should be built around this distinction:

### Performance

> "Can I get this right right now?"

### Learning

> "Can I get this right again in another session?"

### Retention

> "Can I get this right after several days?"

### Mastery

> "Can I get this right after a long period without practice?"

The app should progressively move sentences from the first category toward the last.

---

# 18. Desired User Experience

The learner should eventually feel that the app "knows what I know."

If they repeatedly get a sentence right, the app should stop wasting much time on it.

If they get a sentence wrong, it should return more frequently.

If they haven't seen a sentence for a while, the app should occasionally test it again.

If they continue to get it right after increasingly long gaps, the app should gradually conclude:

> **"You know this. You don't need to practice it much anymore."**

But if the learner eventually forgets it, the app should recognize that and temporarily bring it back into active practice.

The goal is therefore not to maximize the learner's **current score**.

The goal is to maximize the number of sentences for which the system has strong evidence of **durable long-term knowledge**.


---

# 19. Multi-Language Support

The learner has a **native language** and can learn **one or more desired (target) languages**.

- Users can add, manage, and switch between multiple target languages (e.g., Spanish, French, Japanese, German).
- Sentence collections, study sessions, Focus Mode queues, and mastery statistics are scoped to the currently active target language.
- Mastery and performance history are tracked independently per sentence within each target language.

---

# 20. Sentence Management & CSV Upload

Learners provide their own study material by uploading a **CSV file** of sentences.

- Each row in the CSV pairs a sentence in the learner's **native language** with the corresponding sentence in the **desired target language** (optionally specifying the target language column or importing into the currently selected target language).
- Uploaded sentences start with the **New** learning status unless matching sentences already exist (in which case duplicates can be skipped or updated without losing learning history).
- Learners can browse, search, filter by mastery status (`New`, `Learning`, `Familiar`, `Consolidating`, `Mastered`), and manage their imported sentences per language.

---

# 21. Speech Synthesis (ElevenLabs API)

The app integrates with **ElevenLabs** for natural text-to-speech playback of target-language sentences.

- The user can enter and securely save their **ElevenLabs API Key** in the app's Settings screen.
- Users can optionally configure voice preferences (e.g., Voice ID / model) per target language.
- Generated audio for sentences should be cached locally on the device so repeated playback across sessions does not consume unnecessary API quota.

---

# 22. App Navigation & Core Screens

The app provides a clear navigation structure (bottom navigation bar and top app bar with language switcher/drawer) covering:

1. **Dashboard / Home** — Shows the active target language, overall mastery breakdown (`New`, `Learning`, `Familiar`, `Consolidating`, `Mastered`), recent session scores, and quick entry points to start a **Standard Review** or **Focus Mode** session.
2. **Practice / Study** — Supports both **Standard Spaced Review** and **Focus Mode** (starting with 3–5 sentences, prioritizing weak sentences, and expanding gradually), with ElevenLabs audio playback and thumbs-up / thumbs-down self-grading.
3. **Sentences & CSV Import** — Displays the sentence library for the active target language, status badges, and an action to upload/import sentences from a `.csv` file.
4. **Languages** — Allows selecting the native language and adding, removing, or switching between multiple desired target languages.
5. **Settings** — Allows configuring the **ElevenLabs API Key**, voice settings, and adjustable spaced-mastery interval preferences.
