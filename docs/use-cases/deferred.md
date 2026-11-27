# Deferred Functionality

Functionality analysed in the bachelor's thesis that is not part of the first version of the
application. It is kept here in its original wording so that it can be added in a later version.
The use cases in this directory describe the scope of the first version.

| Functionality | Use cases | Replaced in the first version by |
|---------------|-----------|----------------------------------|
| Comments at specific moments of an exercise video (time stamps on the video timeline) | UC05 | One comment from the coach on each video, without a time stamp |
| Exercise alternation within a superset (two-level superset) | UC02, UC03, UC04, UC05 | Regular supersets: every exercise of a superset is performed in each round |
| The client's reply to the coach's feedback | UC05 | The client reads the feedback; the conversation continues with the feedback on the next workout |
| Prepared quick replies for the overall feedback | UC05 | The coach writes the overall feedback as text |
| Account settings of the profile: notifications, units, language | – (design only) | Notifications only in the app (`007`), weights in kilograms, the app in English |
| Editing the profile, messages to the coach, browsing the exercise library from the profile | – (design only) | The profile is read-only; the library is browsed while building a block (UC02) |

The original Figma frames are kept on the page **TBD** of the Figma file, each with a note on what
was changed in the current design (see `docs/design/figma-screens.md`).

## Comments on the video timeline (UC05)

Original steps of the main success scenario:

- 5\. The coach opens the exercise video and adds comments to specific moments of the video.
- 6\. The coach sends the comments. The system delivers them to the client all at once and marks
  the video as reviewed.
- 9\. The client views the feedback, including the comments on the video timeline, and can reply
  to it.

## The client's reply to the feedback (UC05)

Original step 9 of the main success scenario: "The client views the feedback, including the comments
on the videos, and can reply to it."

## Quick replies for the overall feedback (UC05)

Original step 7 of the main success scenario: "The coach writes overall feedback on the workout,
optionally using prepared quick replies, and sends it."

## Account settings and editing of the profile

The Figma design of the profile includes an "Account" section with notification settings, the
choice of units (kg) and the app language. No use case covers them. Localization of the app (the
language setting) is planned for a later version; until then the app is in English.

The profile also shows a pencil button for editing the profile, a message button on the client's
coach card and, for the coach, an "Exercise library" row with the number of exercises. No use case
covers editing the profile, messages or browsing the library outside building a block, so the first
version shows the profile read-only.

## Exercise alternation within a superset

### UC02 – Creating and editing a training plan

Step 7 referred to the alternative flow: "Selected exercises can be linked into a superset with a
specified number of rounds (a two-level superset with exercise alternation is described in
alternative flow 7b)."

**7b – Exercise alternation within a superset (two-level superset)**

- 7b.1 If a superset contains at least three exercises, the system displays an alternation button (chain icon) between every two adjacent exercises. The coach uses it to turn on alternation for a pair of exercises.
- 7b.2 The system groups both exercises into an alternating pair within the superset: the first exercise is performed in odd rounds, the second in even rounds. The other exercises of the superset are performed in every round.
- 7b.3 For the alternating exercises, the coach sets the number of sets of each exercise separately (e.g. a superset with 4 rounds: exercise A 2 sets in rounds 1 and 3, exercise B 2 sets in rounds 2 and 4, exercise C 4 sets in every round), as well as reps, RPE, weight targets and the note.
- 7b.4 By pressing the button again, the coach cancels the alternation; the exercises then remain a regular part of the superset. The flow continues with step 7 of the main success scenario.

**9b – The number of sets does not match the number of superset rounds**

- 9b.1 The sum of the sets of the alternating exercises does not match the number of superset rounds (or an exercise performed in every round does not have sets for all rounds). The system points out the mismatch and does not save the block.
- 9b.2 The coach adjusts the number of rounds or sets and the flow continues with step 9 of the main success scenario.

### UC03 – Viewing the current workout

Step 4: "For alternating exercises in a superset, it states which exercise they alternate with and
in which rounds they are performed."

### UC04 – Logging workout progress

- Step 4: exercises in supersets show "where applicable which exercise they alternate with".
- Step 8: the summary shows the best set for each exercise "(for alternating exercises, including
  the rounds in which they were performed)".

### UC05 – Providing feedback to the client

Step 4: "For alternating exercises in a superset, it states in which rounds they were performed."
