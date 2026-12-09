# Figma – Screen Index

Source: Figma file `R2OHWABmO6U76IdqiberzM` ("BP fitness aplikace"), page **App design v2** (`125:9220`).
Frame link: `https://www.figma.com/design/R2OHWABmO6U76IdqiberzM/?node-id=<node-id with a hyphen instead of a colon>`.

The mapping to use cases is indicative. What is binding is the content of the UI Reference section in the spec of the given feature.
The page has one section per area (Auth, Client – Onboarding, Client – App, Client – Workout, Coach)
with nested sections by topic; the headings below follow them. When a frame is added or changed in
Figma, update this file and put the frame into the matching nested section.

## Foundations and Components

| Frame | node-id | Content |
|-------|---------|-------|
| Foundations / Semantic palette | 173:11771 | semantic colors and their roles |
| Foundations / Icons | 126:9223 | `icon/*` icon set |
| Button | 126:9456 | Primary, Dark, Secondary, Destructive |
| Tab bar | 126:9599 | Role × Active variants |
| Set row | 145:9927 | Logged, Empty |
| Exercise – collapsed | 263:13383 | To do, In progress, Done |
| Alternate toggle | 264:13341 | exercise alternation toggle – deferred, not used in the current design (see TBD) |
| Detail row | 421:16135 | read-only row of personal details: icon tile, label, value (012) |
| Check-in summary | 324:17227 | answers of the pre-workout check-in on a completed workout (sleep, pain, other factors) |
| Loading indicator | 417:15993 | `accent/primary` arc on an `accent/primary-soft` track, shown while a screen or section loads |

Design tokens: `accent/primary`, `accent/secondary`, `accent/tertiary` (+ `*-soft`), `status/warning`,
`status/danger` (+ soft), `text/primary|secondary|tertiary`, `bg/canvas|surface|inset|hero`;
typography `Redesign/*` (Display L, Display Number, Title 1, Body, Body Strong, Caption,
Caption Strong, Micro, Overline); shadows `Redesign/Card`, `Redesign/Float`.

## Auth

### Log in & coach sign-up

| Screen | node-id | UC |
|-----------|---------|----|
| Log in | 180:11781 | UC10 |
| Coach – Sign up | 180:11859 | UC11 |
| Coach – Account created | 180:11948 | UC11, UC09 (1b) |
| Coach – Account created – own training failed | 330:13395 | UC09 (1b) |

### Password reset

| Screen | node-id | UC |
|-----------|---------|----|
| Forgot password | 298:13130 | UC10 |
| Reset link sent | 298:13200 | UC10 |
| Set new password | 298:13245 | UC10 |
| Reset link expired | 298:13309 | UC10 |

## Client – Onboarding

### Invitation & activation

| Screen | node-id | UC |
|-----------|---------|----|
| Client – Invite email | 144:9756 | UC01 |
| Client – Accept invite | 144:9803 | UC01 |
| Client – Create password | 294:13106 | UC01, UC10 |
| Client – Your details | 144:9862 | UC01 |
| Client – Account activated | 144:9973 | UC01 |

### Expired invitation

| Screen | node-id | UC |
|-----------|---------|----|
| Client – Invite expired | 144:10011 | UC01 |
| Client – New invite requested | 144:10044 | UC01 |

## Client – App

### Home

| Screen | node-id | UC |
|-----------|---------|----|
| Home screen | 128:9299 | UC03 |
| Client – Home – all workouts done | 354:14989 | UC03, UC04 |
| Client – Home – no block | 345:13681 | UC03 (2a) |
| Client – Home – next block | 345:13725 | UC03 (2a) |
| Client – Home – can't load | 345:13764 | UC03 |

### Workouts & block detail

| Screen | node-id | UC |
|-----------|---------|----|
| Workouts | 131:9538 | UC03 |
| Client – Workouts – current and next block | 345:14027 | UC03 |
| Client – Workouts – next block | 345:13917 | UC03 (2a) |
| Client – Workouts – no block | 345:13809 | UC03 (2a) |
| Block detail | 132:9538 | UC03 |
| Block detail – past weeks expanded | 132:9719 | UC03, UC06 |
| Client – Block detail – feedback | 376:17275 | UC05 (workouts with coach feedback) |
| Client – Block detail – next block | 345:14691 | UC03 (2a) |

### Progress & history

| Screen | node-id | UC |
|-----------|---------|----|
| Progress | 131:9679 | UC06 |
| Client – Progress – empty | 384:15337 | UC06 (2a) |
| Block detail – past block | 132:9991 | UC06 |
| Block detail – past block – week expanded | 384:15619 | UC06 |

### Profile

| Screen | node-id | UC |
|-----------|---------|----|
| Client – Profile – can't load | 391:17412 | 009 |
| Client – Profile (with "Your details" and "Privacy" 425:16408) | 421:16140 | UC09, UC10 (009), UC01 (012), UC11 (009) |

### My training (coach's own)

| Screen | node-id | UC |
|-----------|---------|----|
| Client – My training (coach) | 184:12152 | UC09 |
| Client – My training (coach) – no block | 330:13132 | UC09 (4a) |

## Client – Workout

### Preview & check-in

| Screen | node-id | UC |
|-----------|---------|----|
| Workout preview | 261:12903 | UC03 |
| Client – Workout preview – next block | 345:14855 | UC03 (2a) |
| Client – Workout preview – can't load | 345:15102 | UC03 (4a) |
| Pre-workout check-in | 146:10494 | UC04 |
| Pre-workout check-in – coach | 354:14667 | UC04 (1a) |

### Workout detail (logging)

| Screen | node-id | UC |
|-----------|---------|----|
| Workout detail | 259:12993 | UC04 |
| Workout detail – 1a expanded | 269:13789 | UC04 |
| Workout detail – 1b expanded | 265:13328 | UC04 |
| Workout detail – exercise swapped | 269:14069 | UC04 |
| Workout detail – fill remaining sets | 354:14084 | UC04 |
| Workout detail – save failed | 354:14381 | UC04 (8a) |
| Workout detail – time entered by hand | 354:15237 | UC04 (5c) |
| Workout time dialog | 354:15379 | UC04 (5c) |
| Discard workout alert | 146:10576 | UC04 |

### Exercise sheets: feedback, video, change request, swap

| Screen | node-id | UC |
|-----------|---------|----|
| Exercise feedback sheet | 147:10461 | UC04, UC08 |
| Exercise feedback sheet – set of the video | 395:16026 | UC08 (3) |
| Exercise feedback sheet – video uploading, upload failed | 395:15900 | UC08 (4, 4a) |
| Request change sheet | 147:10696 | UC04 |
| Exercise feedback sheet – change requested | 147:10576 | UC04 |
| Swap exercise sheet | 147:10802 | UC04 |
| Swap exercise sheet – search results | 147:10852 | UC04 |
| Swap exercise – filters | 225:12636 | UC04 |

### Summary & coach feedback

| Screen | node-id | UC |
|-----------|---------|----|
| Workout summary | 261:13140 | UC04, UC06 (also opened from a completed workout in the block detail) |
| Workout summary – logged by coach | 354:14849 | UC04 (1a) |
| Workout summary – commented | 366:15180 | UC05 (entry to the coach feedback before the review) |
| Workout summary – reviewed | 361:16649 | UC05 (entry to the coach feedback) |
| Workout summary – videos (uploading) | 425:16470 | UC08 (a video waiting for review and a video still uploading) |
| Client – Coach feedback | 195:12278 | UC05 |
| Client – Coach feedback – change request answered | 361:16411 | UC05 (5b) |
| Client – Coach feedback – video no longer available | 395:16236 | UC05 (9), UC08 |

### Exercise results & progress

| Screen | node-id | UC |
|-----------|---------|----|
| Exercise progress sheet | 278:13038 | UC06 |
| Exercise progress sheet – no sessions | 384:15914 | UC06 (1d) |
| Exercise progress sheet – without weight | 384:16056 | UC06 (1d) |
| Exercise results sheet | 425:17603 | UC04 (8, 6a), UC06 (1c.4) – plan, sets, feedback and the change request of a logged exercise |
| Exercise results sheet – coach, swapped exercise | 425:17870 | UC04 (5a, 8), UC05 (4) – a set not logged, no change request |
| Workout summary – exercise feedback | 425:18001 | UC04 (8) – comment and change request icons on the exercise rows |

## Coach

### Home & activity

| Screen | node-id | UC |
|-----------|---------|----|
| Coach – Home | 148:10660 | UC05, UC06 |
| Coach – Home – nothing to review | 376:17090 | UC05 |
| Coach – Home – all on track | 419:16021 | 009 (FR-014) |
| Coach – Home – no clients | 419:16202 | 009 (FR-014a), UC01 |
| Coach – All activity | 148:10875 | UC05 |
| Coach – All activity – logged workout | 384:16366 | UC06 (1b) |

### Clients & invitations

| Screen | node-id | UC |
|-----------|---------|----|
| Coach – Clients | 148:11061 | UC01, UC06, UC09 (1a) |
| Coach – Clients – own training without a block | 330:13247 | UC09 (1a) |
| Coach – Clients – own training | 334:14425 | UC02 (the "(you)" item opens the own client detail) |
| Coach – Invite client | 149:10835 | UC01 |
| Coach – Invite sent | 149:10901 | UC01 |
| Coach – Resend invite | 149:10956 | UC01 |
| Coach – Resend invite sent | 149:11021 | UC01 |

### Client detail & logging for a client

| Screen | node-id | UC |
|-----------|---------|----|
| Coach – Client detail (with "Details") | 421:16312 | UC02, UC06, UC01 (012) |
| Coach – Client details sheet | 421:16524 | UC01, UC02 (012) |
| Coach – Client detail – no block | 333:13264 | UC02 |
| Coach – Client detail – upcoming block | 333:13415 | UC02 |
| Coach – Past block | 150:11230 | UC06 |
| Coach – Log workout for client | 261:13316 | UC04 |

### Block builder

| Screen | node-id | UC |
|-----------|---------|----|
| Coach – New block sheet | 150:11426 | UC02 |
| Coach – New block (empty) | 153:11358 | UC02 |
| Coach – New block – missing data | 333:13654 | UC02 (9a) |
| Coach – New block (copied) (with the client summary) | 421:16679 | UC02 (004, 012) |
| Coach – Adjust copied values | 154:11383 | UC02 |
| Coach – Block builder (workout rows with duration) | 153:11525 | UC02 |
| Coach – Add workout (name and duration) | 153:11462 | UC02 |

### Workout builder

| Screen | node-id | UC |
|-----------|---------|----|
| Coach – Workout builder (name and duration) | 259:12579 | UC02 |
| Coach – Workout builder – 1a expanded | 270:12954 | UC02 |
| Coach – Workout builder – superset without alternation | 269:13383 | UC02 (same as the workout builder since alternation is deferred) |
| Coach – Workout builder – rounds and weight | 334:13445 | UC02 |
| Coach – Workout builder – superset mismatch | 415:16007 | UC02 (9b) |
| Coach – Unit menu | 149:11237 | UC02 |
| Coach – RPE range | 271:13034 | UC02 |
| Coach – Exercise menu | 255:12517 | UC02 |
| Coach – Delete exercise dialog | 255:12549 | UC02 |
| Coach – Discard changes dialog | 336:13674 | UC02 |

### Exercise picker

| Screen | node-id | UC |
|-----------|---------|----|
| Coach – Add exercise | 149:11073 | UC02 |
| Coach – Add exercise – search results | 149:11107 | UC02 |
| Coach – Add exercise – no results | 334:14315 | UC02 |
| Coach – Exercise filters | 225:12527 | UC02 |
| Coach – Replace exercise | 255:12569 | UC02 |

### Feedback inbox & workout review

| Screen | node-id | UC |
|-----------|---------|----|
| Coach – Feedback inbox | 195:12147 | UC05 |
| Coach – Feedback inbox – Reviewed | 198:12206 | UC05 |
| Coach – Feedback inbox – empty | 361:14774 | UC05 |
| Coach – Workout review | 261:13761 | UC05 |
| Coach – Workout review – comment sent and not sent | 361:15139 | UC05 (5a, 6a) |
| Coach – Workout review – change request and reply | 361:15409 | UC05 (5a, 5b) |
| Coach – Workout review – reviewed | 361:15683 | UC05 |
| Coach – Workout review – already reviewed | 361:15951 | UC05 |
| Coach – Workout review – feedback not sent | 361:16128 | UC05 (6a) |
| Coach – Video feedback | 190:12239 | UC05, UC08 |
| Coach – Video feedback – reviewed | 395:16161 | UC05 (6), UC08 |
| Coach – Workout review – change request pending | 425:16661 | UC05 (5b; overall feedback blocked until the request is answered) |
| Coach – Workout review – reviewed, change request pending | 425:16873 | UC05 (5b; reply to a request left pending in a reviewed workout) |
| Coach – Feedback inbox – change request | 425:18201 | UC05 (2), UC04 (6a) – "1 change request" chip |

### Progress

| Screen | node-id | UC |
|-----------|---------|----|
| Coach – Progress | 202:12288 | UC06 |
| Coach – Progress – empty | 384:15431 | UC06 (2a) |

### Export results

| Screen | node-id | UC |
|-----------|---------|----|
| Coach – Export results sheet | 184:11927 | UC07 |
| Coach – Export results – custom range | 407:15872 | UC07 (3a) |
| Coach – Export results – all clients | 407:15999 | UC07 (1a) |
| Coach – Export results – nothing to export | 407:16107 | UC07 (6a) |
| Coach – Export results – file not created | 407:16247 | UC07 (6a) |
| Coach – Export results – creating the file | 418:15993 | UC07 (6) |
| Coach – Export results – exported | 415:15884 | UC07 (7) |

### Profile

| Screen | node-id | UC |
|-----------|---------|----|
| Coach – Profile (with "Privacy" 425:16429) | 202:12513 | UC09, UC10, UC01, UC11 (009) |
| Coach – Profile – can't load | 391:17498 | 009 |

## TBD – deferred functionality

Page **TBD** (`324:13220`) keeps the original frames of functionality moved to a later version
(`docs/use-cases/deferred.md`). Each copy has a note saying why it was deferred and what changed in
the frame on **App design v2**; the frames on **App design v2** are binding.

| Original frame | Original node-id | Deferred functionality |
|----------------|------------------|------------------------|
| Coach – Video feedback | 190:12239 | comments on the video timeline |
| Client – Coach feedback | 195:12278 | comments on the video timeline; the client's reply to the feedback |
| Coach – Feedback inbox – Reviewed | 198:12206 | the client's reply to the feedback ("{client} replied" mark) |
| Coach – Workout review | 261:13761 | prepared quick replies for the overall feedback |
| Coach – Workout builder, – 1a expanded, – superset without alternation | 259:12579, 270:12954, 269:13383 | exercise alternation in a superset |
| Workout preview | 261:12903 | exercise alternation in a superset |
| Workout detail and its variants | 259:12993, 269:13789, 265:13328, 269:14069 | exercise alternation in a superset |
| Workout summary | 261:13140 | exercise alternation in a superset |
| Coach – Log workout for client | 261:13316 | exercise alternation in a superset |
| Coach – Workout review | 261:13761 | exercise alternation in a superset |
| Exercise – collapsed, Alternate toggle | 263:13383, 264:13341 | exercise alternation in a superset |
| Coach – Profile | 202:12513 | editing the profile, the "Exercise library" row, the Account section (notifications, units, language) |
| Coach – Export results sheet | 184:11927 | the "PDF report" format (not implemented; the export offers XLSX and CSV) |
| Profile (client) | 421:16140 | editing the profile, the message button on the coach card, the "Units" row, the Account section (notifications, language) |
