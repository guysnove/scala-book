---
chapter: 24
lesson: 7
---

# Case study: when the stream fails

## Amazon Kinesis, 25 November 2020

On 25 November 2020, AWS added a relatively small amount of capacity to the front end fleet of Kinesis Data Streams, its managed streaming service, in its largest region. Each front end server kept an operating system thread for every other server, so the new capacity pushed every server past the operating system’s thread limit. Kinesis failed for most of the day.

And everything built on it failed too. `CloudWatch` metrics and alarms, `EventBridge`, parts of Lambda, and Cognito, whose web servers blocked on backlogged Kinesis buffers, because of a latent bug. Recovery was slow: the fleet needed a full restart, and servers could only be added back a few hundred per hour. Even AWS’s own status page was delayed, because its posting tool depended on Cognito.

| Limit what grows | Don’t stand still | Know your recovery | Separate |
|---|---|---|---|
| their threads grew with every server; your state grows with every key | a producer should keep a small buffer, and then fail fast | measure how long a replay takes before you need it | queries, checkpoints and topics of their own, so that one failure stays alone |

Lessons for us. Bound what grows: their threads grew with the fleet; our state grows with keys and time unless watermarks and timeouts bound it, which is why we measure state rows. Don’t block on the stream: a producer should buffer with limits and fail fast, not stall the business around it.

Recovery has a speed: know how long replaying Kafka and restoring state takes, before you need it. And isolate: AWS accelerated splitting its fleet into cells. Our five queries have separate checkpoints, topics and sinks, so a failure in one is contained, and when one failed in this chapter, the supervisor restarted the system from its checkpoints.
