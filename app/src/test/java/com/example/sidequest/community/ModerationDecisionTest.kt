package com.example.sidequest.community

import org.junit.Assert.*
import org.junit.Test

class ModerationDecisionTest {
    private val now = 1_900_000_000_000L

    @Test fun futurePendingQuestCanBeApproved() {
        assertNull(ModerationDecision.problem("pending", now + 60_000, true, "", now))
    }
    @Test fun expiredQuestCannotBeApprovedButCanBeDeclined() {
        assertEquals(ModerationDecision.Problem.START_PASSED,
            ModerationDecision.problem("pending", now, true, "", now))
        assertNull(ModerationDecision.problem("pending", now - 1, false, "Event date has passed", now))
    }
    @Test fun declineNeedsAReasonOfThreeToFiveHundredCharacters() {
        for (reason in listOf("", "  ", "ab", "a".repeat(501))) {
            assertEquals(ModerationDecision.Problem.REASON,
                ModerationDecision.problem("pending", now + 1, false, reason, now))
        }
        assertNull(ModerationDecision.problem("pending", now + 1, false, "  abc  ", now))
        assertNull(ModerationDecision.problem("pending", now + 1, false, "a".repeat(500), now))
    }
    @Test fun decidedSubmissionCannotBeReviewedAgain() {
        for (status in listOf("approved", "rejected", "cancelled")) {
            assertEquals(ModerationDecision.Problem.ALREADY_REVIEWED,
                ModerationDecision.problem(status, now + 1, true, "", now))
            assertEquals(ModerationDecision.Problem.ALREADY_REVIEWED,
                ModerationDecision.problem(status, now + 1, false, "Reason", now))
        }
    }
    @Test fun moderatorIsMatchedToTheExactUidRatherThanAnEmailOrDisplayName() {
        assertTrue(ModeratorPolicy.matchesUid("account-uid", "account-uid"))
        assertFalse(ModeratorPolicy.matchesUid("other-uid", "account-uid"))
        assertFalse(ModeratorPolicy.matchesUid("ACCOUNT-UID", "account-uid"))
        assertFalse(ModeratorPolicy.matchesUid("moderator@example.com", "account-uid"))
        assertFalse(ModeratorPolicy.matchesUid(null, "account-uid"))
        assertFalse(ModeratorPolicy.matchesUid("", ""))
    }

    @Test fun runtimePolicyUsesTheConfiguredUidAndDeniesAnonymousUsers() {
        val configuredUid = ModeratorPolicy.MODERATOR_UID
        assertEquals(configuredUid.isNotBlank(), ModeratorPolicy.isModerator(configuredUid))
        assertFalse(ModeratorPolicy.isModerator(configuredUid + "-different-account"))
        assertFalse(ModeratorPolicy.isModerator(null))
    }
}
