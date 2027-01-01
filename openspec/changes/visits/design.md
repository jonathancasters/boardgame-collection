# Design

- **As little as possible**: one row per person per month, with a number and the last day. That day is needed to count it once, and the app already knew when somebody was last here. The other days are not kept.
- **When**: when somebody signs in, and when a device comes back after more than an hour. That write happens already to keep the device signed in. Who stays past midnight is still the same visit.
- **Cleaning up**: each count removes what is older than this month and the eleven before it.
