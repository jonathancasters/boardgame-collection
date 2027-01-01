# Design

- **As little as possible**: one row per person per month, with a number. The last day is only kept in the month itself, to count it once, and the app already knew when somebody was last here.
- **When**: when somebody signs in, and when a device comes back after more than an hour or on a new day.
- **Cleaning up**: every night, what is older than this month and the eleven before it goes away. Backups keep it for 30 days more, and the privacy note says that.
