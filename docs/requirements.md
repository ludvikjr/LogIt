# System Requirements

Functional and non-functional requirements of the LogIt application based on the analysis in the
bachelor's thesis. Together with the use cases in `docs/use-cases/`, they define the scope of the
application: each specification in `specs/` lists the requirements it covers and maps them to its
own requirements (FR) and success criteria (SC).

The "Source" column refers to the chapters of the thesis the requirement is based on.

## Functional Requirements

| ID | Requirement | Source | UC |
|----|-------------|--------|----|
| FP01 | A coach can create an account. A client can obtain an account only through an invite from a coach. | ch. 4.2, author's decision | UC01, UC11 |
| FP02 | A coach can invite a new client. | ch. 1 | UC01 |
| FP03 | A user can log in to their account, and after login the features of their role are available. A forgotten password can be reset. | ch. 5.2 (NP02) | UC10 |
| FP04 | A coach MUST be able to create a multi-week training plan for a client, made of workouts with exercises and prescribed set values (repetitions or another amount, RPE, goal or maximum weight, note), including supersets. | ch. 1, 2 | UC02 |
| FP05 | A coach MUST be able to change a training plan at any time and to create a new plan by adjusting a copy of the previous one. | ch. 1, 2 | UC02 |
| FP06 | A client can view on their mobile device the workout they are to complete according to the plan. | ch. 2 | UC03 |
| FP07 | A client can log the values actually achieved directly against the prescribed workout. The logged progress does not overwrite the prescribed plan. | ch. 2 | UC04 |
| FP08 | During a workout, a client can swap an exercise for another one or ask the coach to change the exercise in the plan. | ch. 2, 3 | UC04, UC05 |
| FP09 | A client MUST be able to fill in a form before a workout (sleep, pain, other factors). The coach can see the answers. | ch. 2, 3 | UC04, UC05 |
| FP10 | A coach can log a workout on behalf of a client. | ch. 1, 2 | UC04 |
| FP11 | A client can attach a comment, a video and the actual RPE to a specific exercise of a workout. | ch. 2 | UC04, UC08 |
| FP12 | A coach has an overview of the workouts awaiting review and can give the client feedback on exercises, videos and the whole workout. | ch. 1, 2 | UC05 |
| FP13 | Both the client and the coach MUST be able to view the workout history, the plan completion and the progress of results in individual exercises. The coach can view an overview of the recent activity of their clients. | ch. 1, 2 | UC06 |
| FP14 | A coach can export the results of clients to a file for further processing. | ch. 2 | UC07 |
| FP15 | A coach can use the application for their own training according to their own plan. | ch. 2, 4.2 (author's decision) | UC09 |

## Non-Functional Requirements

The non-functional requirements are grouped by the characteristics of the ISO/IEC 25010:2023 product
quality model. The requirements resulting from the protection of personal data form a separate
category, because they are not a product quality characteristic but obligations set by the GDPR.

| ID | Characteristic | Requirement | Source |
|----|----------------|-------------|--------|
| NP01 | Flexibility | The application is available for iOS and Android with the same scope of features. | Thesis objectives |
| NP02 | Security | A client has access only to their own data. A coach has access only to the data of the clients they work with. Permissions MUST be verified on the server, not only in the user interface. | OWASP ASVS |
| NP03 | Security | Passwords MUST meet the OWASP ASVS 5.0 level L1 rules: at least 8 characters, an allowed length of at least 64 characters, a check against a list of the most common passwords and no required character types. | OWASP ASVS |
| NP04 | Security | Passwords are not stored in readable form, only as a hash created by an algorithm intended for storing passwords. The same applies to login tokens and tokens in links. | OWASP Forgot Password Cheat Sheet; OWASP ASVS |
| NP05 | Security | Neither login, password reset nor the attempt limit may reveal whether an account exists for the entered email. The exception is signup, where the system points out an email that is already in use (UC11). | OWASP ASVS; values set by the author |
| NP06 | Security | A login expires after 30 days of inactivity and ends with logout. A password reset link is valid for 1 hour, an invite for 7 days. Both are single use, and issuing a new link invalidates the previous one. | OWASP ASVS; NIST SP 800-63B-4; OWASP Forgot Password Cheat Sheet; values set by the author |
| NP07 | Security | All communication between the application and the server is encrypted (HTTPS). Responses containing personal data are not cached. Login credentials are kept on the device in the secure storage of the operating system. | OWASP ASVS; OWASP MASVS-STORAGE-1 |
| NP08 | Security | After five failed login attempts with the same email within 15 minutes, the system rejects further attempts with that email for 15 minutes, even with the correct password. | OWASP ASVS; OWASP Forgot Password Cheat Sheet |
| NP09 | Security | Videos are available only to the client and their coach and are never accessible through a public link. Links for playing a video are time-limited. | OWASP ASVS |
| NP10 | Privacy | The answers of the pre-workout check-in, height and weight are health data. The application collects only the data the use cases need and processes it only with the explicit consent of the user, which is stored together with the version of the Privacy Policy. Health data MUST NOT appear in the application logs. Uploaded videos contain no location or other recording metadata. | GDPR; OWASP ASVS |
| NP11 | Privacy | Videos are deleted 90 days after the coach's review, or 90 days after the workout was saved when they were never reviewed. Videos of a workout that was not finished are deleted after 24 hours. An invite that was not accepted is deleted together with the client's name and email 30 days after it expired, unless the coach sends a new one. Records of sent emails contain neither the content of the email nor the link and are deleted after 90 days; records of failed login attempts after one day. | GDPR; OWASP ASVS; periods set by the author |
| NP12 | Reliability | When saving a workout or uploading a video fails, the entered values are preserved and the user can retry the action. | ISO/IEC 25010; author's decision |
| NP13 | Interaction capability | Logging a set during a workout MUST take as few actions as possible, at most two taps per set. | ch. 2 (logging between sets); value set by the author |
| NP14 | Maintainability | The domain rules of the application (validation of the training plan, completion of weeks and blocks, calculation of the estimated 1RM and personal records) and the authorization checks of all endpoints that return or change user data are covered by automated tests. The main flow of logging a workout is verified by a user interface test. | author's decision (follows NP02) |

### Notes on the chosen values

- **NP05, NP08**: OWASP ASVS requires documented and implemented protection against password
  guessing but sets neither the number of attempts nor the lockout period. The values block automated
  password guessing while a user who mistypes a few times is limited only briefly. The lockout is
  counted per entered email regardless of whether an account exists for it, so that the lockout
  message does not reveal who uses the application.
- **NP06**: Neither OWASP ASVS nor the OWASP Forgot Password Cheat Sheet sets specific validity
  periods. 30 days corresponds to the upper bound of the overall login limit that NIST SP 800-63B-4
  recommends for the lowest authentication level. The password reset link is short-lived to limit
  the risk of misuse but leaves the user enough time to open the email. The invite is valid longer
  because the client may not respond right away; the 7 days come from the user interface design.
