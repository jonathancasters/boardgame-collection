# Proposal

## Why

Friends would love to know how often they won. Until now the app did not keep that on purpose. That changes.

## What Changes

- **Changes a fixed rule**: the app now keeps who won. Places and scores are optional
- After a play is logged, one extra page asks who won. One tap is enough, and it can be skipped or filled in later
- The page of a game shows who won last, who won most, and the highest score ever
- Every friend sees who won. So a friend can see that somebody played a game, which only the owner saw before. Who did not win stays hidden for people who were not there
- The privacy note says so
- Out of scope: teams with a name, scores per round, pointing out who lost, and results that friends fill in

## Capabilities

### New Capabilities
- `play-results`: who won, in which place, and with how many points

### Modified Capabilities
- `play-tracking`: what friends see of a play
- `access-control`: friends may know who won
