# Feature Specification: Providing Feedback to the Client

**Feature ID**: `007-coach-feedback`

**Created**: 2026-11-26

**Status**: Draft

**Input**: Providing feedback to the client according to use case UC05 (full text in `docs/use-cases/UC05.md`). The coach opens the feedback overview from the home screen; it lists the workouts awaiting review, only those in which the client wrote a comment or uploaded a video, each with the client, the workout name, the waiting time and the number of comments and videos. The coach selects a workout and the workout review shows the summary (duration, number of sets, volume, exercise swaps), the pre-workout check-in answers (sleep, pain, other factors; health data), the exercises awaiting feedback with the client's comment, actual RPE and video, and the other exercises with the achieved values. The coach writes a comment on an exercise (on a video, or a reply to a comment without a video, 5a) and sends it; the comment is delivered to the client. The coach writes overall feedback on the workout and sends it (prepared quick replies are deferred, `docs/use-cases/deferred.md`); the workout moves to the reviewed ones and the client is notified. If sending fails (6a), the app reports it, offers a retry and keeps the comment as an unsent draft that the client does not see. The client views the feedback, including the comments on exercises; the client's reply to the feedback is deferred (`docs/use-cases/deferred.md`). The change requests stored as pending by `006` are answered in the review. Uploading videos is UC08; one comment per video without time stamps replaces the deferred comments on the video timeline (`docs/use-cases/deferred.md`). Exercise progress opened from the review is UC06; exercise alternation is deferred. Change requests are no longer sent during the workout but with the saved workout, so that the coach receives no feedback before the client finishes (changes `006` and UC04 6a.2). Terminology follows `006`: "check-in" for the pre-workout form and "actual RPE" for the difficulty rating. Builds on 001–006.

**Use cases**: UC05 (including 5b, the response to change requests from UC04 6a)

## Use Case Coverage *(mandatory)*

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC05 | Trigger – a workout awaiting feedback opened from the feedback overview | US1 | FR-001 – FR-005 |
| UC05 | Trigger – a workout awaiting feedback opened from the home screen | US4 | FR-027, FR-028 |
| UC05 | Preconditions – the coach is logged in; the client logged a workout with a comment or a video | US1 | FR-001, FR-002, FR-026 |
| UC05 | Main success scenario, steps 1–2 – the overview of workouts awaiting review | US1 | FR-001 – FR-005 |
| UC05 | Main success scenario, steps 3–4 – the workout review: summary, check-in, exercises awaiting feedback, other exercises | US1 | FR-006 – FR-010 |
| UC05 | Main success scenario, steps 5–6 – a comment on the exercise video, the video marked as reviewed | – | Out of Scope (videos, UC08) |
| UC05 | 5a – replying to a client's comment without a video | US2 | FR-011 – FR-015 |
| UC05 | Main success scenario, steps 7–8 – overall feedback, the workout moved to the reviewed ones, the client notified | US1, US3 | FR-016 – FR-022, FR-037 |
| UC05 | Main success scenario, step 9 – the client views the feedback | US3 | FR-023 – FR-025 |
| UC05 | 6a – the feedback could not be sent | US1, US2 | FR-014, FR-019 |
| UC05 | Postconditions – feedback saved with the workout and the exercises, client notified, workout among the reviewed ones (30 days), unsent comments not shown, workout stays awaiting review on failure | US1, US2, US3, US4 | FR-003, FR-013, FR-014, FR-018, FR-019, FR-022, FR-029 |
| UC05 | 5b – responding to a change request (UC04 6a, left for UC05 by `006`) | US5 | FR-030 – FR-033 |
| UC04 | 6a.2 – the change request is sent to the coach with the saved workout (changed by this feature) | US5 | FR-034, FR-035 |
| UC04 | 5c – entering the workout time by hand, offered as an explicit action (changed by this feature) | – | FR-036 |

### Out of Scope

- Videos in the feedback overview and the workout review: the number of videos, opening an exercise video, the coach's comment on each video, marking a video as reviewed and the client viewing the comments on videos (UC05 steps 5–6 and the video part of steps 2, 4 and 9; Figma 190:12239 and the video parts of 261:13761 and 195:12278) – delivered with uploading videos (UC08), because a workout has no videos before UC08 exists.
- Comments at specific moments of an exercise video (time stamps on the video timeline) – deferred (`docs/use-cases/deferred.md`).
- The client's reply to the coach's feedback – deferred (`docs/use-cases/deferred.md`); the client reads the feedback and the conversation continues with the feedback on the next workout (Clarifications).
- Exercise alternation within a superset ("in which rounds they were performed", UC05 step 4) – deferred.
- Opening the progress of an exercise from the workout review (UC05 step 4) – UC06.
- Recent activity of the coach and the "All activity" overview (Figma 148:10875) – UC06 1b.
- The coach's Progress tab statistics (including reviewed videos) – UC06 1a.
- Feedback on a workout in which the client wrote no comment (and uploaded no video) – not in UC05 (preconditions); the coach sees such a workout in its summary (`006`).
- Editing or deleting a sent comment or overall feedback – not in UC05.
- Prepared quick replies for the overall feedback – deferred (`docs/use-cases/deferred.md`); the coach writes the feedback as text (Clarifications).
- Push notifications – the client is notified in the app (Clarifications).
- Changing the plan from a change request – the coach edits the plan in the block editor (UC02, `004`).
- Past blocks in the client detail and in the client's Workouts tab – UC06.


## Clarifications

### Session 2026-11-26

- Q: Are the video parts of UC05 delivered with this feature or with uploading videos (UC08)? → A: With UC08. This feature covers the client's comments and actual RPE; the number of videos, the video player, the comment on each video and marking a video as reviewed come together with uploading videos.
- Q: How is the client notified about the feedback (UC05 step 8)? → A: In the app only: the client's "Recent activity" lists "{coach} reviewed your workout" marked as new until the client opens it. Push notifications are not part of this feature.
- Q: How does the coach respond to a change request? → A: With the comment on the exercise; the request is then marked as answered and the client sees the reply. A pending request alone puts the workout among those awaiting review. The plan is changed only in the block editor (`004`). Added to UC05 as alternative flow 5b.
- Q: What happens to a change request sent during a workout that the client then discards? → A: The coach receives no feedback until the client finishes the workout: a change request is sent together with the saved workout, like the comments and the actual RPE, and a discarded workout sends none. This replaces the `006` clarification "sent immediately"; UC04 6a.2 was changed accordingly.
- Q: Can the client reply to the coach's feedback (UC05 step 9)? → A: No. The reply is deferred (`docs/use-cases/deferred.md`); the client reads the feedback, and the conversation continues with the feedback on the next workout. UC05 step 9 was changed accordingly.

### Session 2026-11-27

- Q: Are the prepared quick replies of the overall feedback kept? → A: No. They are deferred (`docs/use-cases/deferred.md`); the coach writes the feedback as text. UC05 step 7 was changed accordingly.
- Q: What does the review card on the coach's home show? → A: As in Figma: the number of workouts to review with the avatars of the clients waiting longest, opening the overview, which sorts the workouts; with nothing to review it shows "0 workouts to review".
- Q: Is entering the workout time by hand discoverable? → A: The workout detail gets an explicit "Enter time manually" action (FR-036).
- Q: How does the client see which workouts have feedback? → A: The block detail marks them with "Feedback" (FR-037).

### Session 2026-12-09

- Q: Can the coach send the overall feedback while a change request of the workout is pending? → A: No. A sent overall feedback closes the review for further exercise comments, and the comment is the only answer to a request, so the request would stay pending for good. The overall feedback is possible only when every change request of the workout is answered (FR-017); UC05 5b.3 was changed accordingly. A workout already reviewed with a request still pending keeps the reply to that request (FR-021).
- Q: Does the review of a video count as coach feedback in the workout summary and the block detail? → A: Yes. A workout whose only feedback is a video review (`010`) shows the entry to the coach feedback in the summary and "Feedback" in the block detail like a workout with an exercise comment (FR-024, FR-037).

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP07 | Logging actual values against the plan | FR-036 |
| FP08 | Exercise swap and change request | FR-030, FR-031, FR-032, FR-033, FR-034, FR-035 |
| FP09 | Pre-workout check-in visible to the coach | FR-007 |
| FP12 | Overview of workouts awaiting review; feedback | FR-001, FR-002, FR-003, FR-004, FR-006, FR-008, FR-009, FR-011, FR-012, FR-013, FR-016, FR-017, FR-018, FR-020, FR-021, FR-022, FR-023, FR-024, FR-025, FR-027, FR-028, FR-029, FR-037, SC-003 |
| NP02 | Access only to own data / own clients, checked on the server | FR-026, SC-005 |
| NP10 | Health data, explicit consent, no health data in logs | FR-010 |
| NP12 | No loss of entered values on failure, retry | FR-005, FR-014, FR-015, FR-019, SC-004 |
| NP14 | Automated tests of domain rules and authorization | SC-003, SC-004, SC-005 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Review a workout and send overall feedback (Priority: P1)

The coach opens the feedback overview. It lists the workouts in which a client wrote a comment, the longest waiting first, with the client, the workout name, how long it has been waiting and the number of comments. The coach opens one: the workout review shows the workout summary (duration, sets, volume and swaps), the client's check-in answers, the exercises with the client's comment and actual RPE, and the other exercises with the achieved values. The coach writes overall feedback on the workout and sends it. The workout moves from the workouts awaiting review to the reviewed ones, and the client sees the feedback with the workout.

**Why this priority**: The main success scenario of UC05 without videos. It closes the loop between logging and coaching and gives the comments written in `006` a recipient; on its own it is a usable review.

**Independent Test**: As a client, log one workout with a comment on one exercise and one workout without any comment. As the coach, check that only the first one is in the overview, open it, check its content, send overall feedback, and check that it moved to the reviewed ones; as the client, open the workout and read the feedback.

**Acceptance Scenarios**:

1. **Given** a client's workout saved with a comment on one exercise, **When** the coach opens the feedback overview, **Then** the workout is listed with the client's name, the workout name, the waiting time since it was saved and one comment.
2. **Given** a client's workout saved with only an actual RPE and no comment, **When** the coach opens the overview, **Then** the workout is not listed.
3. **Given** three workouts awaiting review saved 3 days, 1 day and 2 hours ago, **When** the coach opens the overview, **Then** they are listed from the one waiting longest.
4. **Given** the overview, **When** the coach opens a workout, **Then** the review shows the client, the workout name and date, the duration, the completed sets, the total volume, the swapped exercises ("Swapped from {original}"), the check-in answers, the exercises awaiting feedback with the client's comment and actual RPE with its band (e.g., "RPE 8 · Hard"), and the other exercises with their top set.
5. **Given** the review, **When** the overall feedback is empty, **Then** it cannot be sent.
6. **Given** overall feedback, **When** the coach sends it, **Then** the feedback is saved with the workout, the workout leaves the workouts awaiting review and appears among the reviewed ones, and the review shows the feedback as sent and accepts no further comments.
7. **Given** no connection, **When** the coach sends the overall feedback, **Then** the app reports that the feedback cannot be sent, keeps the text as an unsent draft, offers a retry, and the workout stays awaiting review; the client does not see the draft (6a).
8. **Given** a reviewed workout, **When** the client opens it, **Then** they see the coach's overall feedback with the coach's name and the date.
9. **Given** no workout awaiting review, **When** the coach opens the overview, **Then** it says that there is nothing to review.

---

### User Story 2 - Comment on an exercise (Priority: P2)

In the workout review the coach chooses to reply to an exercise with the client's comment, writes a comment and sends it. The comment is delivered to the client immediately and shown with the exercise. If sending fails, the comment stays as an unsent draft that the client does not see, and the coach retries.

**Why this priority**: Alternative flow 5a; feedback tied to a specific exercise is what the interviews asked for, but the review can be finished with overall feedback alone.

**Independent Test**: In a workout with comments on two exercises, send a comment to one, fail to send the other without a connection, check the unsent draft, retry it, and check as the client that both comments are shown with their exercises.

**Acceptance Scenarios**:

1. **Given** an exercise awaiting feedback, **When** the coach chooses to reply, **Then** a text field for the comment opens with the client's comment above it.
2. **Given** a written comment, **When** the coach sends it, **Then** it is saved with the exercise, shown in the review as sent with the time, and the exercise no longer offers a reply.
3. **Given** a sent comment, **When** the client opens the feedback of the workout, **Then** the comment is shown with the exercise under the client's own comment, also before the overall feedback is sent.
4. **Given** no connection, **When** the coach sends a comment, **Then** the app reports that the comment cannot be sent, keeps it with the exercise marked as not sent and offers a retry; the client does not see it (6a).
5. **Given** an unsent comment, **When** the coach leaves the review and opens it again, also after the app was closed, **Then** the comment is still there as not sent; the coach can retry or delete it.
6. **Given** an unsent comment, **When** the coach tries to send the overall feedback, **Then** the app points out the unsent comment and the overall feedback is sent only after the comment is sent or deleted.

---

### User Story 3 - The client is notified and views the feedback (Priority: P3)

When the coach sends the overall feedback, the client is notified (FR-022). The client opens the feedback and sees the coach's overall feedback and, for each exercise, their own comment and actual RPE together with the coach's comment.

**Why this priority**: Steps 8–9 of UC05; the client gets the feedback without asking for it, but the feedback is already readable through US1.

**Independent Test**: Review a workout with one exercise comment and overall feedback, check the notification on the client's side, open the feedback and check that the item is no longer marked as new.

**Acceptance Scenarios**:

1. **Given** the coach sent the overall feedback, **When** the client opens the home screen, **Then** "Recent activity" shows "{coach} reviewed your workout" with the date and the workout name, marked as new.
2. **Given** the item, **When** the client opens it, **Then** the coach feedback screen shows the workout name and date, the coach's overall feedback, and the exercises with the client's comment, actual RPE and the coach's comment; the item is no longer marked as new.
3. **Given** a workout with sent exercise comments but no overall feedback yet, **When** the client opens the workout summary, **Then** it shows "{coach} commented on your workout", and its feedback shows the comments without the overall feedback.

---

### User Story 4 - Workouts to review on the home screen and reviewed workouts (Priority: P4)

The coach's home screen shows how many workouts await review, with the clients waiting longest, and the card opens the overview, where the workouts are sorted from the one waiting longest. The overview also has the reviewed workouts of the last 30 days, which open the review read-only with the feedback.

**Why this priority**: The trigger of UC05 from the home screen and the postcondition with the reviewed workouts; it makes the review easy to find, but US1 works from the overview alone.

**Independent Test**: With four workouts awaiting review, check the home card, open the overview from it, review a workout, and check that the count decreased and the workout is among the reviewed ones; with none left, check that the card shows 0.

**Acceptance Scenarios**:

1. **Given** four workouts awaiting review, **When** the coach opens the home screen, **Then** the review card below "Needs attention" shows "4 workouts to review", the avatars of the three clients waiting longest, the number of client comments and the day the oldest workout has been waiting since.
2. **Given** the review card, **When** the coach taps it, **Then** the feedback overview opens with the workout waiting longest first.
3. **Given** a workout reviewed today, **When** the coach opens the reviewed workouts, **Then** it is listed with the client, the workout name and the review date, newest first.
4. **Given** a workout reviewed 31 days ago, **When** the coach opens the reviewed workouts, **Then** it is not listed.
5. **Given** no workout awaiting review, **When** the coach opens the home screen, **Then** the review card shows "0 workouts to review" / "Nothing is waiting for your feedback".

---

### User Story 5 - Answer a change request (Priority: P5)

In the review, an exercise with the client's change request shows the planned exercise, the exercise the client proposes, the reason and "Pending". The coach answers it with a comment on the exercise; the request is then answered and the client sees the coach's answer. If the coach agrees, they change the plan in the block editor.

**Why this priority**: The response to UC04 6a, which `006` left for this feature; requests are rare compared with comments.

**Independent Test**: As a client, add a change request in a workout without other comments, check that the coach does not see it yet, and save the workout; as the coach, check that the workout awaits review, answer the request with a comment, and check as the client that the request is answered with the coach's comment and that the plan did not change.

**Acceptance Scenarios**:

1. **Given** a saved workout whose only feedback is a change request, **When** the coach opens the overview, **Then** the workout is listed as awaiting review.
2. **Given** the review, **When** an exercise has a change request, **Then** it shows the planned exercise, "{exercise} instead", the reason and "Pending" among the exercises awaiting feedback.
3. **Given** the change request, **When** the coach sends a comment on the exercise, **Then** the request becomes answered and no longer shows "Pending".
4. **Given** an answered request, **When** the client opens the feedback, **Then** the request shows that the coach answered it, with the coach's comment.
5. **Given** an answered request, **When** the plan is checked, **Then** it is unchanged until the coach edits it in the block editor.
6. **Given** a change request added during a workout in progress, **When** the coach opens the overview, **Then** the request is not there; **When** the client saves the workout, **Then** the workout awaits review with the request.
7. **Given** a change request added during a workout, **When** the client discards the workout, **Then** no request is sent to the coach.

---

### Edge Cases

- A workout is logged by the coach on behalf of the client (`006` 1a) with a comment written by the coach. It does not await review.
- A workout of the coach's own training (`003`) has comments. It does not await review; the coach is its only reader.
- A workout of a past week or of a finished block awaits review. It can still be reviewed; the read-only rule applies to the logged values, not to feedback.
- A client stops being an active client while their workouts await review. The workouts disappear from the overview and the review is refused.
- The coach reviews the same workout on two devices. The second overall feedback is refused with a message that the workout has already been reviewed, and the review is shown as reviewed.
- An exercise comment or the overall feedback is sent again after the answer was lost. No second comment or feedback is created.
- The client commented on an exercise that was swapped. The exercise is shown as swapped from the original, with the comment.
- The client commented on an exercise left without filled sets. It still awaits feedback and is shown as not performed.
- An exercise has a comment and a change request. Both are shown; one comment from the coach answers both.
- A change request is pending. The overall feedback cannot be sent until the coach answers the request with a comment (FR-017).
- A workout was reviewed while its change request was still pending. The read-only review still offers the reply to that request; the comment answers it (FR-021).
- A comment or the overall feedback is long. Each is limited to 1 000 characters.
- The coach logs out with unsent comments or feedback. The drafts are deleted from the device.
- The client logs more workouts after a review than recent activity shows. The review item leaves the list even if it was not opened; the feedback stays reachable from the workout summary (FR-024).
- The client opens a workout that is not yet reviewed and has no sent comments. There is no coach feedback to show; the summary is shown as in `006`.
- Another coach or another client asks for the review or the feedback. The system refuses it.

## Requirements *(mandatory)*

### Functional Requirements

**Workouts awaiting review**

- **FR-001**: A saved workout of a client MUST await review when at least one of its exercises has a comment from the client (`006` FR-025) or a pending change request (FR-035). Workouts with no such exercise, workouts logged by the coach (`006` FR-039) and workouts of the coach's own training MUST NOT await review. Videos are added to this rule by UC08.
- **FR-002**: The feedback overview MUST list the workouts awaiting review of the coach's active clients, the one waiting longest first; each row MUST show the client's name, the workout name, the waiting time since the workout was saved, the number of exercises with a client comment and the first client comment with its actual RPE.
- **FR-003**: The feedback overview MUST also list the reviewed workouts: those reviewed in the last 30 days, the newest review first, each with the client's name, the workout name, and the review date. Older reviewed workouts leave the list; in the client detail a reviewed workout of the current week opens its review (FR-029), and past weeks and blocks of the client are UC06.
- **FR-004**: With no workout awaiting review, the overview MUST say that there is nothing to review.
- **FR-005**: If the overview or a review cannot be loaded, the app MUST report it and offer a retry.

**The workout review**

- **FR-006**: The workout review MUST show the client's name, the workout name and date, and the summary: duration, completed sets ("N of M"), total volume and the swapped exercises with "Swapped from {original}", computed as in the workout summary (`006` FR-021).
- **FR-007**: The review MUST show the check-in answers the client gave: sleep, pain or soreness and other factors (`006` FR-004); a skipped check-in (`006` FR-005) shows no check-in section.
- **FR-008**: The review MUST show the exercises awaiting feedback (with a client comment or a change request) first, in workout order, each with its label, name, prescription, the top set computed as in the workout summary (`006` FR-021), the client's comment, the actual RPE with its band (`006` FR-025), the change request (FR-030) and either the reply action or the coach's sent comment; the card header opens the exercise results (`013` FR-001).
- **FR-009**: The review MUST then show the other exercises in workout order with their label, name, prescription and the top set computed as in the workout summary (`006` FR-021); an exercise left without filled sets MUST be shown as not performed. A row opens the exercise results (`013` FR-001).
- **FR-010**: The check-in answers are health data: they MUST be visible only to the client and their coach and MUST NOT appear in application logs (constitution III). The texts of comments and feedback MUST NOT appear in application logs either, because clients use them to describe pain and health.

**Comments on exercises**

- **FR-011**: An exercise awaiting feedback MUST offer a reply that opens a comment field (1–1 000 characters) with the client's comment shown above it, and a send action enabled with a non-empty comment.
- **FR-012**: The coach MUST be able to send one comment per exercise; a sent comment MUST NOT be editable, and the exercise MUST then show the comment with the time it was sent instead of the reply action.
- **FR-013**: A sent comment MUST be saved with the exercise of the log entry and be visible to the client immediately (UC05 step 6), also before the overall feedback is sent. Sending a comment MUST NOT change the plan or the logged values.
- **FR-014**: If sending a comment fails, the app MUST report "Can't send the comment. Check your connection and try again.", keep the comment with the exercise marked as not sent and offer a retry (6a). An unsent comment MUST NOT be visible to the client; it MUST stay on the coach's device after leaving the review and closing the app until it is sent or deleted by the coach, and MUST be deleted on logout.
- **FR-015**: Sending a comment MUST be idempotent: a retry after a send whose answer was lost MUST NOT create a second comment.

**Overall feedback**

- **FR-016**: The review MUST offer overall feedback on the workout as text (1–1 000 characters).
- **FR-017**: Sending the overall feedback MUST be possible only with non-empty text, with no unsent exercise comment and with no pending change request (FR-030); with an unsent comment, the app MUST point it out so that the coach sends or deletes it first, and with a pending change request it MUST say "Answer the change request before you send the feedback.". The system MUST refuse the overall feedback of a workout with a pending change request.
- **FR-018**: Sending the overall feedback MUST save it with the workout, the coach and the time, mark the workout as reviewed, move it from the workouts awaiting review to the reviewed ones and notify the client (FR-022). The review of a reviewed workout MUST be read-only and show the comments and the overall feedback.
- **FR-019**: If sending the overall feedback fails, the app MUST report "Can't send the feedback. Check your connection and try again.", keep the text as an unsent draft and offer a retry; the workout MUST stay awaiting review and the draft MUST NOT be visible to the client (6a).
- **FR-020**: Sending the overall feedback MUST be idempotent; overall feedback for a workout that has already been reviewed MUST be refused with "This workout has already been reviewed." and the review shown as reviewed.
- **FR-021**: Sending the overall feedback MUST NOT require a comment on every exercise awaiting feedback; once the workout is reviewed, no further exercise comments MUST be accepted, except the comment on an exercise whose change request is still pending, which answers the request (FR-031).

**The client's view**

- **FR-022**: When the workout is reviewed, the client MUST be notified: the client's "Recent activity" (`006` FR-024) MUST list the review as "{coach} reviewed your workout" with the date and the workout name, marked as new until opened, and opening it MUST show the coach feedback.
- **FR-023**: The coach feedback screen MUST show the workout name and date, the coach's overall feedback with the coach's name and date, and the exercises with the client's comment, actual RPE and change request together with the coach's comment.
- **FR-024**: The coach feedback MUST be reachable from the "Recent activity" item and from the summary of the workout opened from the block detail or the past weeks (`006` FR-023). The summary MUST show the entry as soon as the coach sent at least one exercise comment or video review (`010`): "{coach} commented on your workout" before the overall feedback is sent and "{coach} reviewed your workout" after it, each with the date and the number of comments, a video review counting as a comment.
- **FR-025**: Exercise comments MUST be shown in the coach feedback as soon as they are sent, also before the overall feedback is sent.

**Access**

- **FR-026**: Only the coach of an active client MUST be able to read the client's workouts awaiting review and their reviews and send comments and overall feedback; only the client MUST be able to read the feedback on their workouts. Every other request MUST be refused (constitution III).

**Entry points for the coach**

- **FR-027**: The coach's home screen MUST show the review card below "Needs attention": "{n} workouts to review", the avatars of up to three clients whose workouts wait longest, and "{n} comments · oldest since {day}". With no workout awaiting review it MUST show "0 workouts to review" / "Nothing is waiting for your feedback".
- **FR-028**: Tapping the review card MUST open the feedback overview, where the workouts are sorted from the one waiting longest (FR-002).
- **FR-029**: Opening a workout that awaits review or was reviewed from the client detail (`006` FR-037) MUST open its workout review; other completed workouts open their summary as in `006`.

**Change requests**

- **FR-030**: A pending change request (FR-035) MUST be shown with its exercise in the review: the planned exercise, "{exercise} instead", the reason and "Pending".
- **FR-031**: Sending the coach's comment on an exercise with a pending change request MUST mark the request as answered with the comment and the time.
- **FR-032**: The client MUST see an answered request with the coach's comment in the coach feedback instead of "Pending".
- **FR-033**: Answering a change request MUST NOT change the plan or the logged workout; the coach changes the plan in the block editor (`004`).

**Change requests sent with the workout (changes `006`)**

- **FR-034**: The request sheet MUST offer "Add request" with the note "{coach} gets the request when you finish the workout. Today's workout and your plan stay the same."; adding a request MUST keep it with the workout in progress on the device (`006` FR-017), and the feedback sheet MUST then show "Change request" / "{exercise} instead" / "{coach} gets it when you finish the workout" / "Pending". This replaces the immediate sending of `006` FR-034 and the send error of `006` FR-036.
- **FR-035**: Change requests MUST be sent together with the saved workout (`006` FR-018) and stored as pending for the coach only then, linked to the logged exercise they were made for. A discarded workout MUST send no change request (replaces `006` FR-032 and FR-035 in this point); if saving fails, the requests stay with the workout like its other values (`006` FR-019).

**Workout time (changes `006`)**

- **FR-036**: The workout detail MUST offer an explicit action "Enter time manually" under the start time, and "Change time" when the time was entered by hand, that opens the workout time dialog (`006` FR-016a); tapping the time itself keeps working.

**Feedback in the block detail**

- **FR-037**: The client's block detail MUST mark a completed workout that has coach feedback (a sent exercise comment, a video review (`010`) or the overall feedback) with "Feedback", in the current week and in the past weeks (`006` FR-023); opening the workout shows its summary with the entry to the coach feedback (FR-024).

### Key Entities

- **Workout log (log entry)** (`006`): gains the review state: awaiting review (from saving, FR-001) or reviewed with the time of the review.
- **Exercise comment**: the coach's comment on a logged exercise: logged exercise, coach, text, time sent. At most one per logged exercise. An unsent comment exists only on the coach's device.
- **Workout feedback**: the coach's overall feedback on a log entry: log entry, coach, text, time sent. At most one per log entry; sending it marks the log entry as reviewed.
- **Change request** (`006`): sent with the log entry and linked to its logged exercise (FR-035); gains the state Answered with the answering comment and its time.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Coach – Feedback inbox | 195:12147 | US1 | The feedback overview with the workouts awaiting review: rows with the client, the workout name, the waiting time, the number of comments and the first comment with its "RPE {n} · {band}"; the switch to the reviewed workouts. The number of videos belongs to UC08. |
| Coach – Feedback inbox – Reviewed | 198:12206 | US4 | The reviewed workouts with the client, the workout name and the review date. |
| Coach – Feedback inbox – empty | 361:14774 | US1 | "Waiting" without a count; "Nothing to review" / "Workouts show up here when a client comments on an exercise or asks to change one." |
| Coach – Workout review | 261:13761 | US1, US2, US5 | Client, workout name and date; summary tiles (duration, sets, volume, swaps); the check-in answers (Check-in summary 324:17227); the exercises awaiting feedback with the client's comment, actual RPE "RPE 8 · Hard" and the reply action; the other exercises with their top set; the overall feedback field and the send action. The video player, the video count and the progress icon belong to UC08 and UC06. |
| Coach – Workout review – comment sent and not sent | 361:15139 | US2 | Sent comment under the client's comment with "Sent · {time}"; unsent comment faded with "Not sent", "Can't send the comment. Check your connection and try again.", "Retry" and "Delete"; "Send or delete the unsent comment before you send the feedback." above the disabled "Send feedback". |
| Coach – Workout review – feedback not sent | 361:16128 | US1 | "Can't send the feedback. Check your connection and try again." above "Send feedback". |
| Coach – Workout review – already reviewed | 361:15951 | US1 | The note "This workout has already been reviewed." above the read-only review. |
| Coach – Workout review – reviewed (read-only) | 361:15683 | US1, US4, US5 | "Comments on exercises · N" with the client's comments, the answered change request ("Answered") and the sent comments with "Sent · {time}"; "Overall feedback" with "Sent · {date, time}"; no send action. |
| Coach – Workout review – change request and reply | 361:15409 | US2, US5 | The planned exercise in the exercise header; "{exercise} instead", "Pending" and the reason in quotes; the open comment field under it with "Cancel" and "Send"; an exercise with a client comment and the "Reply" action. The answered request is in 361:15683. |
| Coach – Workout review – change request pending | 425:16661 | US1, US5 | The pending request with "Reply"; "Answer the change request before you send the feedback." above the disabled "Send feedback" (FR-017). |
| Coach – Workout review – reviewed, change request pending | 425:16873 | US5 | The read-only review with a request still "Pending" and "Reply" under it (FR-021). |
| Request change sheet | 147:10696 | US5 | "Add request"; "{coach} gets the request when you finish the workout. Today's workout and your plan stay the same." (FR-034). |
| Exercise feedback sheet – change requested | 147:10576 | US5 | "Change request" / "{exercise} instead" / "{coach} gets it when you finish the workout" / "Pending". |
| Coach – Home (review card) | 148:10660 | US4 | The card below "Needs attention" with the avatars of the clients waiting longest, "{n} workouts to review" and "{n} comments · oldest since {day}" (videos belong to UC08); it opens the overview. Recent activity and the bell belong to other UCs. |
| Coach – Home – nothing to review | 376:17090 | US4 | "0 workouts to review" / "Nothing is waiting for your feedback" with a check. |
| Client – Coach feedback | 195:12278 | US3, US5 | Workout name and date; the coach's overall feedback with the coach's name and date; the exercises with the client's comment, actual RPE and the coach's comment. The video part belongs to UC08. |
| Client – Coach feedback – change request answered | 361:16411 | US3, US5 | Exercises with "RPE {n} · {band} · 1 comment from {coach}", the client's comment, the answered change request ("Answered") and the coach's comment. |
| Client – Home (recent activity) | 128:9299 | US3 | The "Recent activity" item "{coach} reviewed your workout" with the date and the workout name, marked as new until opened. |
| Workout summary – reviewed | 361:16649 | US3 | Card "{coach} reviewed your workout" / "{date} · N comments" with a chevron under the hero; it opens the coach feedback. |
| Client – Block detail – feedback | 376:17275 | US3 | The chip "Feedback" before the check of a completed workout with coach feedback (FR-037); the same in the past weeks. |
| Workout detail – timer | 259:12993, 354:15237 | – | "Enter time manually" under "Started at {time}"; "Change time" under "Entered by hand" (FR-036). |
| Workout summary – commented | 366:15180 | US3 | The same card as "{coach} commented on your workout" / "{date} · N comment(s)" when exercise comments were sent and the overall feedback was not. |

**Figma components used**: Button (Primary, Secondary), Check-in summary, Set row, Exercise – collapsed, chips, text field, `icon/*` and the components of `006`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A coach opens the workout waiting longest from the home screen through the overview and sends overall feedback in under 1 minute.
- **SC-002**: A coach reviews a workout with comments on three exercises, comments on each and sends overall feedback in under 5 minutes.
- **SC-003**: The overview lists exactly the workouts with a client comment or a pending change request; verified by tests with workouts with and without comments, logged by the coach and from own training.
- **SC-004**: No unsent comment or feedback is visible to the client, and none is lost when sending fails; verified by tests of the failed send and the retry.
- **SC-005**: Every request to read or send feedback on another coach's client or another client's workout is refused; verified by authorization tests for each endpoint.
- **SC-006**: 4 of 5 test participants who are coaches review a workout and send feedback without help, and 4 of 5 who are clients find and read the feedback without help.

## Assumptions

- The waiting time counts from the moment the workout was saved.
- The coach writes at most one comment per exercise; without videos, a comment is a reply to the client's comment (5a).
- A workout awaits review until the overall feedback is sent; there is no other way to mark it reviewed.
- Feedback can be given on workouts of past weeks and finished blocks; only the logged values are read-only there.
- The reviewed workouts in the overview cover the last 30 days (UC05 postconditions); older ones are reached through the client's past weeks and blocks (UC06).
- The coach's recent activity on the home screen is UC06 1b.
