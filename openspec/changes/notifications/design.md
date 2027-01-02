# Design

## Context

The app is a website that people put on their home screen. Browsers can receive messages for a website that is closed, through the service of the browser maker (Google, Apple, Mozilla, Microsoft). On an iPhone this only works from the home screen, from iOS 16.4.

## Decisions

- **Web Push without a library.** The standards are small: RFC 8291 to encrypt and RFC 8292 to sign. Java has everything for it, and the example in RFC 8291 is a test. The known library for Java is old and brings a large one along.
- **The app makes its own key.** It is made at the first start and kept in the database, so there is nothing to fill in on the server.
- **A device is a session.** What a browser needs to receive messages belongs to its session and is deleted with it. So signing out, replacing an invite and removing a friend all stop the notifications, without code for it.
- **Only known services.** A browser tells where its messages go, so a friend could make the server call any address. Only the four services are accepted, over HTTPS, and redirects are not followed.
- **Game nights announce what happened.** `GameNights` publishes an event, and `notifications` listens after the transaction. Game nights know nothing of notifications.
- **One at a time, in the background.** Nobody waits for a service of a phone maker, and a change cannot overtake the invitation.
- **Nobody can keep the others waiting.** A test and an answer wait a moment, and asking again in the meantime adds nothing. A person has at most five devices, and a device that gives trouble does not stop the rest.
- **No second try.** A message that a service does not accept is lost. The app itself always shows how it is.
- **The service worker only shows notifications.** It keeps no pages, so nobody sees an old version of the app.

## Risks

- Apple stops sending to an app that gets a message and shows nothing. The worker always shows one.
- For how it looks on a real phone there is no test. That is what the trial is for.
