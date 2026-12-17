package com.example

import com.example.data.CollegeRightsRegistry
import com.example.data.SecurityToolRegistry
import com.example.model.ComplaintAuthority
import com.example.model.SecurityCategory
import com.example.model.SecurityExecutionMode
import com.example.model.StudentAgeGroup
import com.example.model.SubscriptionTier
import com.example.model.UserWallet
import com.example.util.SecurityLocalProcessor
import com.example.videoeditor.AspectRatioPreset
import com.example.videoeditor.ExportBitrateTier
import com.example.videoeditor.ExportConfig
import com.example.videoeditor.ExportResolution
import com.example.videoeditor.SubtitleCue
import com.example.videoeditor.TimelineClip
import com.example.videoeditor.TimelineEditingEngine
import com.example.videoeditor.TrackType
import com.example.videoeditor.VideoEditorMediaEngine
import com.example.videoeditor.VideoEditorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewSuitesAndVideoEditorTest {

    @Test
    fun testSecuritySuiteHasExactly100ToolsAcross10Categories() {
        val allTools = SecurityToolRegistry.allTools
        assertEquals("Security Suite must contain exactly 100 tools", 100, allTools.size)
        assertEquals(10, SecurityCategory.entries.size)

        SecurityCategory.entries.forEach { category ->
            val inCat = SecurityToolRegistry.getToolsByCategory(category)
            assertEquals(
                "Category ${category.displayName} must contain ${category.expectedCount} tools",
                category.expectedCount,
                inCat.size
            )
        }

        val uniqueIds = allTools.map { it.id }.toSet()
        assertEquals("All 100 Security tool IDs must be unique", 100, uniqueIds.size)

        allTools.forEach { tool ->
            assertTrue("Security tool id must start with sec_: ${tool.id}", tool.id.startsWith("sec_"))
            assertTrue("Tool name must not be blank: ${tool.id}", tool.name.isNotBlank())
            assertTrue("Tool inputs must not be empty: ${tool.id}", tool.inputs.isNotEmpty())
            val sysPrompt = SecurityToolRegistry.buildSystemPrompt(tool)
            assertTrue(sysPrompt.contains("STRICTLY DEFENSIVE & ETHICAL SECURITY POLICY"))
        }

        // Verify local tools exist and use local execution mode
        val localCount = allTools.count { it.executionMode == SecurityExecutionMode.LOCAL_DETERMINISTIC }
        assertTrue("Expected offline deterministic tools in Security Suite", localCount >= 9)
    }

    @Test
    fun testSecurityLocalProcessorPrivacyPasswordHashPhishingAndRedaction() {
        // 1. Weak vs Strong password & raw password NEVER echoed in output
        val secretSample = "MyUltraSecretPass#9942!"
        val strongReport = SecurityLocalProcessor.analyzePasswordStrength(secretSample)
        val weakReport = SecurityLocalProcessor.analyzePasswordStrength("123456")
        assertTrue(strongReport.scoreOutOf100 > weakReport.scoreOutOf100)
        assertEquals("Critical", weakReport.rating)

        val localOut = SecurityLocalProcessor.executeLocalToolIfSupported(
            "sec_password_strength",
            mapOf("password" to secretSample)
        )
        assertNotNull(localOut)
        assertFalse(
            "Password strength report must NEVER echo raw tested password",
            localOut!!.contains(secretSample)
        )

        val pwdTool = SecurityToolRegistry.getToolById("sec_password_strength")!!
        val redactedSummary = SecurityToolRegistry.buildRedactedInputSummary(pwdTool, mapOf("password" to secretSample))
        assertFalse(redactedSummary.contains(secretSample))

        // 2. Password & passphrase generation
        val generated = SecurityLocalProcessor.generateSecurePassword(20, includeSymbols = true)
        assertEquals(20, generated.length)
        val phrase = SecurityLocalProcessor.generatePassphrase(5, "-")
        assertTrue(phrase.split("-").size >= 6) // 5 words + numeric suffix

        // 3. Cryptographic hashes & checksum match
        val hashes = SecurityLocalProcessor.computeAllHashes("AerovantAI")
        val sha256 = hashes["SHA-256"]!!
        assertEquals(64, sha256.length)
        assertTrue(SecurityLocalProcessor.verifyChecksum(sha256.uppercase(), sha256))
        assertFalse(SecurityLocalProcessor.verifyChecksum(sha256, "deadbeef"))

        // 4. Phishing URL detection
        val suspicious = SecurityLocalProcessor.analyzeUrlForPhishing("http://192.168.1.55/verify-kyc-upi/login.apk")
        assertTrue(suspicious.riskScore >= 70)
        val safe = SecurityLocalProcessor.analyzeUrlForPhishing("https://www.ugc.gov.in")
        assertTrue(safe.riskScore < suspicious.riskScore)

        // 5. PII & secret redaction
        val rawLog = "Authorization: Bearer abcdef1234567890abcd googleKey=AIzaSyA1234567890abcdefghij email=user@example.com"
        val (hitCount, redacted) = SecurityLocalProcessor.scanAndRedactSecrets(rawLog)
        assertTrue(hitCount >= 3)
        assertFalse(redacted.contains("abcdef1234567890abcd"))
        assertFalse(redacted.contains("AIzaSyA1234567890abcdefghij"))
        assertFalse(redacted.contains("user@example.com"))
    }

    @Test
    fun testCollegeStudentRights20ToolsAndIndiaSafeguards() {
        val tools = CollegeRightsRegistry.allTools
        assertEquals("College Student Rights & Safety AI must contain exactly 20 tools", 20, tools.size)
        assertEquals(20, tools.map { it.id }.toSet().size)

        // Ensure Teacher Physical Assault Help asks age group and has verified sources
        val assaultTool = tools.firstOrNull { it.id == "rights_teacher_physical_assault" }
        assertNotNull(assaultTool)
        assertTrue(assaultTool!!.requiresAgeGroupCheck)
        assertEquals(ComplaintAuthority.POLICE, assaultTool.defaultAuthority)

        assertTrue(CollegeRightsRegistry.VERIFIED_SOURCES_DATE.isNotBlank())
        assertTrue(CollegeRightsRegistry.LEGAL_INFORMATION_DISCLAIMER.contains("NOT formal legal advice"))
        assertTrue(CollegeRightsRegistry.physicalAssaultEvidenceChecklist.size >= 5)

        // Verify all official portals & helplines are present
        val sourceUrls = CollegeRightsRegistry.verifiedSources.joinToString(" ") { it.url }
        assertTrue(sourceUrls.contains("ugc.gov.in"))
        assertTrue(sourceUrls.contains("indiacode.nic.in"))
        assertTrue(sourceUrls.contains("nalsa.gov.in"))
        assertTrue(sourceUrls.contains("antiragging.in"))
        assertTrue(sourceUrls.contains("education.gov.in"))
        assertTrue(sourceUrls.contains("digitalpolice.gov.in"))

        val numbers = CollegeRightsRegistry.emergencyHelplines.map { it.number }.toSet()
        assertTrue(numbers.containsAll(listOf("112", "1800-180-5522", "181", "1098", "1930", "15100")))

        // Minor (<18) vs Adult (18+) produces distinct guidance notes & draft tags
        assertNotEquals(StudentAgeGroup.MINOR_UNDER_18.guidanceNote, StudentAgeGroup.ADULT_18_PLUS.guidanceNote)

        // All 7 authorities produce structured editable drafts without inventing facts
        ComplaintAuthority.entries.forEach { authority ->
            val draft = CollegeRightsRegistry.buildEditableComplaintTemplate(
                tool = assaultTool,
                authority = authority,
                ageGroup = StudentAgeGroup.MINOR_UNDER_18,
                studentName = "",
                institutionName = "",
                incidentDateLocation = "",
                incidentSummary = "",
                evidenceNotes = ""
            )
            assertTrue(draft.contains("Below 18 (Minor)"))
            assertTrue(draft.contains("[Insert Exact Date, Time & Location]"))
            assertTrue(draft.contains(CollegeRightsRegistry.VERIFIED_SOURCES_DATE))
        }
    }

    @Test
    fun testVideoEditorTimelineSrtEstimationAndWatermarkEntitlements() {
        // 1. Timeline split, mergeWithNext, and reorderSameTrack
        val clip1 = TimelineClip(
            id = "v1",
            title = "Scene 1",
            trackType = TrackType.VIDEO,
            startMs = 0L,
            durationMs = 6000L
        )
        val clip2 = TimelineClip(
            id = "v2",
            title = "Scene 2",
            trackType = TrackType.VIDEO,
            startMs = 6000L,
            durationMs = 4000L
        )

        val splitClips = TimelineEditingEngine.splitClip(listOf(clip1, clip2), "v1", 2500L)
        assertEquals(3, splitClips.size)
        assertEquals(2500L, splitClips[0].durationMs)
        assertEquals(3500L, splitClips[1].durationMs)
        assertEquals(2500L, splitClips[1].startMs)

        val merged = TimelineEditingEngine.mergeWithNext(listOf(clip1, clip2), "v1")
        assertEquals(1, merged.size)
        assertEquals(10_000L, merged[0].durationMs)

        val reordered = TimelineEditingEngine.reorderSameTrack(listOf(clip1, clip2), "v1", moveLater = true)
        assertEquals(6000L, reordered.first { it.id == "v1" }.startMs)
        assertEquals(0L, reordered.first { it.id == "v2" }.startMs)

        // 2. SRT export & parse round-trip
        val cues = listOf(
            SubtitleCue(id = "s1", startMs = 500L, endMs = 3200L, text = "Welcome to Aerovant Studio"),
            SubtitleCue(id = "s2", startMs = 3500L, endMs = 6500L, text = "4K Export Ready")
        )
        val srt = VideoEditorMediaEngine.subtitlesToSrt(cues)
        val parsed = VideoEditorMediaEngine.parseSrt(srt)
        assertEquals(2, parsed.size)
        assertEquals("Welcome to Aerovant Studio", parsed[0].text)
        assertEquals(3500L, parsed[1].startMs)

        // 3. Resolution alignment & file size estimate
        val (w4k, h4k) = VideoEditorMediaEngine.resolveDimensions(ExportResolution.K4, AspectRatioPreset.RATIO_16_9)
        assertEquals(0, w4k % 16)
        assertEquals(0, h4k % 16)
        assertEquals(3840, w4k)
        assertEquals(2160, h4k)

        val lowBytes = VideoEditorMediaEngine.estimateOutputBytes(
            durationMs = 15_000L,
            config = ExportConfig(ExportResolution.P720, 30, ExportBitrateTier.LOW)
        )
        val highBytes = VideoEditorMediaEngine.estimateOutputBytes(
            durationMs = 15_000L,
            config = ExportConfig(ExportResolution.K4, 60, ExportBitrateTier.HIGH)
        )
        assertTrue(lowBytes > 0L)
        assertTrue(highBytes > lowBytes)

        // 4. Watermark entitlement checks: Free must stay watermarked; Pro/Owner can remove
        val freeWallet = UserWallet(userId = "u_free", planId = SubscriptionTier.FREE.id, isOwner = false)
        val proWallet = UserWallet(userId = "u_pro", planId = SubscriptionTier.PRO.id, isOwner = false)
        assertFalse(VideoEditorViewModel.canRemoveWatermark(freeWallet, hasOwnerMasterAccess = false))
        assertTrue(VideoEditorViewModel.canRemoveWatermark(proWallet, hasOwnerMasterAccess = false))
        assertTrue(VideoEditorViewModel.canRemoveWatermark(freeWallet, hasOwnerMasterAccess = true))
    }
}
