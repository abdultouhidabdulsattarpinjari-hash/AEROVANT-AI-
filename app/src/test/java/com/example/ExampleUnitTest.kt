package com.example

import com.example.data.ToolRegistry
import com.example.model.SubscriptionTier
import com.example.model.ToolCategory
import com.example.model.UserWallet
import com.example.model.adFreeStatusLabel
import com.example.model.hasAdFreeAccess
import com.example.model.shouldShowBannerAds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testToolRegistryIntegrity() {
    val tools = ToolRegistry.allTools
    // Verify all 216 modular tools exist in registry
    assertEquals(216, tools.size)
    assertEquals(36, ToolRegistry.advancedAiTools.size)

    // Verify Hugging Face FLUX.1 & Wan 2.1/2.2 studios are registered
    val fluxTool = ToolRegistry.getToolById("studio_flux_realistic_image")
    assertNotNull("FLUX.1 studio tool must exist", fluxTool)
    val womanVideoTool = ToolRegistry.getToolById("studio_cinematic_woman_video")
    assertNotNull("Cinematic Woman Video studio tool must exist", womanVideoTool)
    assertTrue(
      "Video studio must expose Real MP4 Video mode",
      womanVideoTool?.inputs?.any { it.id == "output_mode" && it.options.any { opt -> opt.contains("Real MP4 Video") } } == true
    )

    // Verify all categories are populated
    ToolCategory.entries.forEach { category ->
      val toolsInCategory = ToolRegistry.getToolsByCategory(category)
      assertTrue("Category ${category.name} should have tools", toolsInCategory.isNotEmpty())
    }

    // Verify all tools have valid ids, names, descriptions, and non-empty prompt templates
    tools.forEach { tool ->
      assertTrue("Tool id must not be blank", tool.id.isNotBlank())
      assertTrue("Tool name must not be blank: ${tool.id}", tool.name.isNotBlank())
      assertTrue("Tool promptTemplate must not be blank: ${tool.id}", tool.userPromptTemplate.isNotBlank())
      assertNotNull("Tool category must not be null", tool.category)
      assertTrue("Tool creditCost must be > 0", tool.creditCost > 0)
    }
  }

  @Test
  fun testSubscriptionTiersAndWatermarkRules() {
    // Free plan must have watermark
    assertTrue("Free plan should have watermark", SubscriptionTier.FREE.hasWatermark)
    assertFalse("Free plan is not Pro", SubscriptionTier.FREE.isPro)

    // Pro tiers must NOT have watermark
    val proTiers = listOf(
      SubscriptionTier.PRO_LITE,
      SubscriptionTier.PRO,
      SubscriptionTier.PRO_PLUS,
      SubscriptionTier.ULTRA,
      SubscriptionTier.ULTRA_PRO,
      SubscriptionTier.ADVANCED
    )
    proTiers.forEach { tier ->
      assertTrue("${tier.displayName} must be Pro", tier.isPro)
      assertFalse("${tier.displayName} must not have watermark", tier.hasWatermark)
    }
  }

  @Test
  fun testOwnerEntitlements() {
    val ownerWallet = UserWallet(
      userId = "owner_verified_uid",
      email = "verified-owner-test@example.com",
      isOwner = true,
      role = "OWNER",
      planId = SubscriptionTier.ULTRA_PRO.id,
      creditsBalance = 999999
    )

    val tier = SubscriptionTier.fromId(ownerWallet.planId)
    assertTrue("Owner should be identified as owner", ownerWallet.isOwner)
    assertTrue(
      "Owner Master Access must unlock dynamically via verified server claim/flag",
      com.example.model.OwnerEntitlementPolicy.hasMasterOwnerAccess(ownerWallet, hasOwnerClaim = true)
    )
    assertFalse("Owner output should never have watermark", tier.hasWatermark)
  }

  @Test
  fun testViewModelConstructorsExistForReflection() {
    assertNotNull(com.example.ui.viewmodel.MainViewModel::class.java.getConstructor(android.app.Application::class.java))
    assertNotNull(com.example.ui.viewmodel.ToolRunnerViewModel::class.java.getConstructor(android.app.Application::class.java))
    assertNotNull(com.example.ui.viewmodel.WorkspaceViewModel::class.java.getConstructor(android.app.Application::class.java))
    assertNotNull(com.example.ui.viewmodel.ChatViewModel::class.java.getConstructor())
  }

  @Test
  fun testCreditUsageAnalyticsSeriesAndBreakdown() {
    val nowMs = 1_765_584_000_000L // fixed timestamp
    val oneDayMs = 24L * 60L * 60L * 1000L

    val txs = listOf(
      com.example.model.CreditTransaction(
        id = "1",
        userId = "u1",
        amount = -12L,
        type = "TOOL_EXECUTION",
        toolId = "studio_cinematic_woman_video",
        description = "Ran Cinematic Real Woman Video Studio",
        createdAt = com.google.firebase.Timestamp(java.util.Date(nowMs))
      ),
      com.example.model.CreditTransaction(
        id = "2",
        userId = "u1",
        amount = -5L,
        type = "TOOL_EXECUTION",
        toolId = "studio_flux_realistic_image",
        description = "Ran FLUX.1 Photorealistic 4K Studio",
        createdAt = com.google.firebase.Timestamp(java.util.Date(nowMs - oneDayMs))
      ),
      com.example.model.CreditTransaction(
        id = "3",
        userId = "u1",
        amount = 50L,
        type = "DAILY_FREE",
        description = "Daily credits",
        createdAt = com.google.firebase.Timestamp(java.util.Date(nowMs))
      )
    )

    val series7d = com.example.ui.components.CreditUsageAnalytics.buildDailyUsageSeries(
      transactions = txs,
      range = com.example.ui.components.UsageTimeRange.DAYS_7,
      nowMillis = nowMs
    )
    assertEquals(7, series7d.size)
    assertEquals(17L, series7d.sumOf { it.creditsSpent })
    assertEquals(50L, series7d.sumOf { it.creditsEarned })
    assertEquals(12L * 450L + 5L * 320L, series7d.sumOf { it.estimatedTokens })

    val breakdown = com.example.ui.components.CreditUsageAnalytics.buildUsageBreakdown(
      transactions = txs,
      range = com.example.ui.components.UsageTimeRange.DAYS_7,
      nowMillis = nowMs
    )
    assertEquals(2, breakdown.size)
    assertEquals("Video Studio (Wan)", breakdown[0].label)
    assertEquals(12L, breakdown[0].creditsSpent)
    assertEquals("4K Visual Studio (FLUX)", breakdown[1].label)
    assertEquals(5L, breakdown[1].creditsSpent)
  }

  @Test
  fun testCreditUsageThresholdAlerts() {
    // Below 80% (78% used) -> NONE
    val walletOk = UserWallet(
      userId = "u1",
      planId = SubscriptionTier.FREE.id,
      creditsBalance = 11L,
      lifetimeCreditsEarned = 50L,
      lifetimeCreditsSpent = 39L,
      isOwner = false
    )
    assertEquals(
      com.example.ui.components.CreditAlertLevel.NONE,
      com.example.ui.components.CreditAlertEvaluator.evaluate(walletOk).level
    )

    // Exactly 80% used (10 of 50 left) -> WARNING_80
    val wallet80 = walletOk.copy(creditsBalance = 10L, lifetimeCreditsSpent = 40L)
    val state80 = com.example.ui.components.CreditAlertEvaluator.evaluate(wallet80)
    assertEquals(com.example.ui.components.CreditAlertLevel.WARNING_80, state80.level)
    assertEquals(80, state80.usagePercent)
    assertTrue(state80.toastMessage.contains("80%"))

    // 95% used (250 of 5000 left on Pro plan) -> CRITICAL_95
    val wallet95 = UserWallet(
      userId = "u2",
      planId = SubscriptionTier.PRO.id,
      creditsBalance = 250L,
      lifetimeCreditsEarned = 5000L,
      lifetimeCreditsSpent = 4750L,
      isOwner = false
    )
    val state95 = com.example.ui.components.CreditAlertEvaluator.evaluate(wallet95)
    assertEquals(com.example.ui.components.CreditAlertLevel.CRITICAL_95, state95.level)
    assertEquals(95, state95.usagePercent)
    assertTrue(state95.toastMessage.contains("95%"))

    // Owner accounts should never trigger low-credit alerts
    val ownerWallet = wallet95.copy(isOwner = true)
    assertEquals(
      com.example.ui.components.CreditAlertLevel.NONE,
      com.example.ui.components.CreditAlertEvaluator.evaluate(ownerWallet).level
    )
  }

  @Test
  fun testHfTokenSanitizationAndSupportedChatModels() {
    val repo = com.example.data.HuggingFaceMediaRepository
    assertEquals(
      "hf_abc123XYZ7890",
      repo.sanitizeToken("  Bearer \"hf_abc123XYZ7890\"  ")
    )
    assertEquals(
      "hf_myToken123456",
      repo.sanitizeToken("HUGGINGFACE_API_TOKEN=hf_myToken123456")
    )
    assertTrue(repo.isValidTokenFormat("hf_abc123XYZ7890"))
    assertFalse(repo.isValidTokenFormat("YOUR_HUGGINGFACE_TOKEN_HERE"))
    assertFalse(repo.isValidTokenFormat("sk-invalid-key-123456"))

    val supportedChatIds = setOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "gemini-3.8-flash")
    val models = com.example.model.AvailableAiModels.models
    assertTrue("Chat models must not be empty", models.isNotEmpty())
    models.forEach { model ->
      assertTrue(
        "Chat model ${model.id} must be a supported Firebase AI text model",
        model.id in supportedChatIds
      )
    }
  }

  @Test
  fun testFreeMediaApiHelpers() {
    val freeRepo = com.example.data.FreeMediaApiRepository
    val pollUrl = freeRepo.buildPollinationsUrl(
      prompt = "Cinematic golden sunset portrait",
      width = 1024,
      height = 576,
      model = "flux",
      seed = 42,
      useGenHost = false
    )
    assertTrue(pollUrl.startsWith("https://image.pollinations.ai/prompt/"))
    assertTrue(pollUrl.contains("model=flux"))
    assertTrue(pollUrl.contains("width=1024"))
    assertTrue(pollUrl.contains("height=576"))
    assertTrue(pollUrl.contains("nologo=true"))

    val genUrl = freeRepo.buildPollinationsUrl(
      prompt = "Cinematic neon street",
      width = 1024,
      height = 1024,
      model = "flux",
      seed = 99,
      useGenHost = true
    )
    assertTrue(genUrl.startsWith("https://gen.pollinations.ai/image/"))
    assertTrue(genUrl.contains("model=black-forest-labs/flux.1-schnell"))

    assertEquals("sk_test123", freeRepo.sanitizeKey("  Bearer \"sk_test123\" "))

    // Dummy / short secrets (e.g., "1234") must never be sent to AI Horde or Pollinations
    assertFalse(freeRepo.isValidAiHordeKey("1234"))
    assertFalse(freeRepo.isValidAiHordeKey("YOUR_AI_HORDE_KEY"))
    assertTrue(freeRepo.isValidAiHordeKey("0000000000"))
    assertTrue(freeRepo.isValidAiHordeKey("AbCdEfGhIjKlMnOpQrStUv"))

    assertFalse(freeRepo.isValidPollinationsKey("1234"))
    assertFalse(freeRepo.isValidPollinationsKey("YOUR_POLLINATIONS_API_KEY_HERE"))
    assertTrue(freeRepo.isValidPollinationsKey("sk_live_abcdefgh12345"))

    val fluxTool = ToolRegistry.getToolById("studio_flux_realistic_image")
    assertNotNull(fluxTool)
    assertTrue(
      "Photo studio must include Gemini, Pollinations, and AI Horde free engines",
      fluxTool?.inputs?.any {
        it.id == "flux_model" &&
          it.options.any { opt -> opt.contains("Gemini") } &&
          it.options.any { opt -> opt.contains("Pollinations") } &&
          it.options.any { opt -> opt.contains("AI Horde") }
      } == true
    )
  }

  @Test
  fun testRealTimeVideoGeneratorHelpers() {
    val freeRepo = com.example.data.FreeMediaApiRepository
    val vidUrl = freeRepo.buildPollinationsVideoUrl(
      prompt = "Cinematic golden hour ocean waves",
      model = "wan",
      durationSec = 5,
      aspectRatio = "9:16 (Portrait / Reel)",
      seed = 777
    )
    assertTrue(vidUrl.startsWith("https://gen.pollinations.ai/video/"))
    assertTrue(vidUrl.contains("model=wan"))
    assertTrue(vidUrl.contains("duration=5"))
    assertTrue(vidUrl.contains("aspectRatio=9:16"))

    val fakeMp4 = byteArrayOf(0, 0, 0, 24, 'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(), 0, 0, 0, 0, 0, 0, 0, 0)
    assertTrue(freeRepo.isValidMp4Bytes(fakeMp4))
    assertFalse(freeRepo.isValidMp4Bytes("not an mp4 payload".toByteArray()))

    val renderer = com.example.util.CinematicMp4Renderer
    listOf("16:9 (Landscape)", "9:16 (Portrait / Reel)", "1:1 (Square)").forEach { aspect ->
      val (w, h) = renderer.resolveVideoDimensions(aspect)
      assertEquals("1080p width for $aspect must be multiple of 16", 0, w % 16)
      assertEquals("1080p height for $aspect must be multiple of 16", 0, h % 16)
      val (hdW, hdH) = renderer.resolveHd720Dimensions(aspect)
      assertEquals("720p width for $aspect must be multiple of 16", 0, hdW % 16)
      assertEquals("720p height for $aspect must be multiple of 16", 0, hdH % 16)
    }
    assertEquals(1920, renderer.alignTo16(1920))
    assertEquals(720, renderer.alignTo16(725))

    val videoStudio = ToolRegistry.getToolById("studio_video_editor")
    val womanVideoStudio = ToolRegistry.getToolById("studio_cinematic_woman_video")
    assertTrue(
      videoStudio?.inputs?.any { it.id == "output_mode" && it.options.firstOrNull()?.contains("1080p MP4") == true } == true
    )
    assertTrue(
      womanVideoStudio?.inputs?.any { it.id == "output_mode" && it.options.firstOrNull()?.contains("1080p MP4") == true } == true
    )
  }

  @Test
  fun testStudentZone55ToolsAndGuardrails() {
    val studentTools = com.example.data.StudentToolRegistry.allTools
    assertEquals("Student Zone must contain exactly 55 tools", 55, studentTools.size)

    // Verify exact category counts: 10, 10, 10, 10, 10, 5
    assertEquals(10, com.example.data.StudentToolRegistry.getToolsByCategory(com.example.model.StudentCategory.STUDY_LEARNING).size)
    assertEquals(10, com.example.data.StudentToolRegistry.getToolsByCategory(com.example.model.StudentCategory.EXAM_PREP).size)
    assertEquals(10, com.example.data.StudentToolRegistry.getToolsByCategory(com.example.model.StudentCategory.SUBJECT_TOOLS).size)
    assertEquals(10, com.example.data.StudentToolRegistry.getToolsByCategory(com.example.model.StudentCategory.WRITING_RESEARCH).size)
    assertEquals(10, com.example.data.StudentToolRegistry.getToolsByCategory(com.example.model.StudentCategory.PRODUCTIVITY).size)
    assertEquals(5, com.example.data.StudentToolRegistry.getToolsByCategory(com.example.model.StudentCategory.CAREER_SKILLS).size)

    // Verify unique IDs, non-blank inputs, and valid prompt templates
    val ids = studentTools.map { it.id }.toSet()
    assertEquals("Every Student Zone tool ID must be unique", 55, ids.size)

    studentTools.forEach { tool ->
      assertTrue("Tool id must start with student_: ${tool.id}", tool.id.startsWith("student_"))
      assertTrue("Tool name must not be blank: ${tool.id}", tool.name.isNotBlank())
      assertTrue("Tool description must not be blank: ${tool.id}", tool.description.isNotBlank())
      assertTrue("Tool inputs must not be empty: ${tool.id}", tool.inputs.isNotEmpty())
      assertTrue("Tool defaultCreditCost must be > 0: ${tool.id}", tool.defaultCreditCost > 0)
      assertEquals(com.example.model.StudentToolStatus.WORKING, tool.status)

      val sysPrompt = com.example.data.StudentToolRegistry.buildSystemPrompt(tool, "Hindi (हिंदी)")
      assertTrue(sysPrompt.contains("NEVER invent fake textbook references"))
      assertTrue(sysPrompt.contains("Hindi (हिंदी)"))
    }

    // Verify search & ViewModel reflection constructor
    assertTrue(com.example.data.StudentToolRegistry.searchTools("math").isNotEmpty())
    assertTrue(com.example.data.StudentToolRegistry.searchTools("resume").isNotEmpty())
    assertNotNull(
      com.example.ui.viewmodel.StudentZoneViewModel::class.java.getConstructor(android.app.Application::class.java)
    )
  }

  @Test
  fun testSeedreamAndSeedanceSupport() {
    val freeRepo = com.example.data.FreeMediaApiRepository
    val seedreamUrl = freeRepo.buildPollinationsUrl(
      prompt = "Photorealistic mountain sunrise",
      width = 1024,
      height = 576,
      model = "seedream",
      seed = 123,
      useGenHost = true
    )
    assertTrue(seedreamUrl.startsWith("https://gen.pollinations.ai/image/"))
    assertTrue(seedreamUrl.contains("model=seedream"))

    val seedreamProUrl = freeRepo.buildPollinationsUrl(
      prompt = "Studio editorial portrait",
      width = 1024,
      height = 1024,
      model = "seedream-pro",
      seed = 456,
      useGenHost = true
    )
    assertTrue(seedreamProUrl.contains("model=seedream-pro"))

    val seedanceUrl = freeRepo.buildPollinationsVideoUrl(
      prompt = "Ocean waves crash at golden hour",
      model = "seedance",
      durationSec = 5,
      aspectRatio = "16:9 (Landscape)",
      seed = 789
    )
    assertTrue(seedanceUrl.startsWith("https://gen.pollinations.ai/video/"))
    assertTrue(seedanceUrl.contains("model=seedance"))

    val seedanceProUrl = freeRepo.buildPollinationsVideoUrl(
      prompt = "Neon futuristic cityscape",
      model = "seedance-pro",
      durationSec = 5,
      aspectRatio = "9:16 (Portrait / Reel)",
      seed = 321
    )
    assertTrue(seedanceProUrl.contains("model=seedance-pro"))
    assertEquals("sk_live_test123", freeRepo.sanitizeKey("POLLINATIONS_API_KEY=sk_live_test123"))

    val videoStudio = ToolRegistry.getToolById("studio_video_editor")
    val womanVideoStudio = ToolRegistry.getToolById("studio_cinematic_woman_video")
    val photoStudio = ToolRegistry.getToolById("studio_flux_realistic_image")
    assertEquals(216, ToolRegistry.allTools.size)
    assertTrue(
      videoStudio?.inputs?.any {
        it.id == "output_mode" &&
          it.options.any { opt -> opt.contains("Seedance") }
      } == true
    )
    assertTrue(
      womanVideoStudio?.inputs?.any {
        it.id == "output_mode" &&
          it.options.any { opt -> opt.contains("Seedance") }
      } == true
    )
    assertTrue(
      photoStudio?.inputs?.any {
        it.id == "flux_model" &&
          it.options.any { opt -> opt.contains("Seedream") }
      } == true
    )
  }

  @Test
  fun testStudyNotesAndFlashcardsPdfMarkdownExport() {
    val exporter = com.example.util.StudyDocumentExporter
    assertEquals(
      "Flashcard_Deck_Biology",
      exporter.sanitizeFileBaseName("Flashcard Deck: Biology!")
    )

    val freeWallet = UserWallet(
      userId = "student1",
      planId = SubscriptionTier.FREE.id,
      isOwner = false
    )
    val proWallet = UserWallet(
      userId = "student2",
      planId = SubscriptionTier.PRO.id,
      isOwner = false
    )

    val flashcardNotes = """
      # Cell Biology Study Notes
      ## Quick Summary
      - Mitochondria produce ATP energy.
      
      Flashcard 1
      Front: What is the powerhouse of the cell?
      Back: Mitochondria generate most of the cell's ATP.
      
      ---
      Review daily using active recall.
    """.trimIndent()

    val freeMd = exporter.formatMarkdown(
      com.example.util.StudyExportPayload(
        toolId = "student_flashcards",
        title = "Cell Biology Flashcards",
        category = "Study & Learning",
        language = "English",
        content = flashcardNotes,
        userWallet = freeWallet
      )
    )
    assertTrue(freeMd.startsWith("# Cell Biology Flashcards"))
    assertTrue(freeMd.contains("Front: What is the powerhouse of the cell?"))
    assertTrue(freeMd.contains("Free Plan"))

    val proMd = exporter.formatMarkdown(
      com.example.util.StudyExportPayload(
        toolId = "student_flashcards",
        title = "Cell Biology Flashcards",
        category = "Study & Learning",
        language = "English",
        content = flashcardNotes,
        userWallet = proWallet
      )
    )
    assertFalse("Pro export must not contain Free Plan footer", proMd.contains("Free Plan"))

    val blocks = exporter.parseDocumentBlocks(flashcardNotes)
    assertTrue(blocks.any { it is com.example.util.StyledPdfBlock.Heading && it.level == 1 })
    assertTrue(blocks.any { it is com.example.util.StyledPdfBlock.Bullet })
    assertTrue(blocks.any { it is com.example.util.StyledPdfBlock.FlashcardHeader })
    assertTrue(blocks.any { it is com.example.util.StyledPdfBlock.FlashcardSide && !it.isAnswer })
    assertTrue(blocks.any { it is com.example.util.StyledPdfBlock.FlashcardSide && it.isAnswer })
    assertTrue(blocks.any { it is com.example.util.StyledPdfBlock.Divider })

    val pdfName = exporter.suggestedFileName(
      com.example.util.StudyExportPayload(
        toolId = "student_flashcards",
        title = "Cell Biology Flashcards",
        category = "Study & Learning",
        language = "English",
        content = flashcardNotes,
        userWallet = proWallet
      ),
      com.example.util.StudyExportFormat.PDF
    )
    assertTrue(pdfName.endsWith(".pdf"))
  }

  @Test
  fun testPomodoroStudyTimerStateAndPresets() {
    val defaultState = com.example.ui.viewmodel.PomodoroUiState()
    assertEquals("25:00", defaultState.formattedTime)
    assertEquals(0f, defaultState.progress, 0.001f)
    assertEquals(25 * 60, defaultState.durationSecondsFor(com.example.ui.viewmodel.PomodoroPhase.FOCUS))
    assertEquals(5 * 60, defaultState.durationSecondsFor(com.example.ui.viewmodel.PomodoroPhase.SHORT_BREAK))
    assertEquals(15 * 60, defaultState.durationSecondsFor(com.example.ui.viewmodel.PomodoroPhase.LONG_BREAK))

    val halfElapsed = defaultState.copy(remainingSeconds = 750, totalPhaseSeconds = 1500)
    assertEquals("12:30", halfElapsed.formattedTime)
    assertEquals(0.5f, halfElapsed.progress, 0.001f)

    val customState = defaultState.copy(
      phase = com.example.ui.viewmodel.PomodoroPhase.SHORT_BREAK,
      focusMinutes = 45,
      shortBreakMinutes = 10,
      longBreakMinutes = 20,
      remainingSeconds = 65,
      totalPhaseSeconds = 600
    )
    assertEquals("01:05", customState.formattedTime)
    assertEquals(45 * 60, customState.durationSecondsFor(com.example.ui.viewmodel.PomodoroPhase.FOCUS))
    assertEquals(10 * 60, customState.durationSecondsFor(com.example.ui.viewmodel.PomodoroPhase.SHORT_BREAK))

    val presets = com.example.ui.viewmodel.StudentZoneViewModel.DEFAULT_POMODORO_PRESETS
    assertEquals(4, presets.size)
    presets.forEach { preset ->
      assertTrue(preset.focusMinutes in com.example.ui.viewmodel.StudentZoneViewModel.MIN_FOCUS_MIN..com.example.ui.viewmodel.StudentZoneViewModel.MAX_FOCUS_MIN)
      assertTrue(preset.shortBreakMinutes in com.example.ui.viewmodel.StudentZoneViewModel.MIN_SHORT_BREAK_MIN..com.example.ui.viewmodel.StudentZoneViewModel.MAX_SHORT_BREAK_MIN)
      assertTrue(preset.longBreakMinutes in com.example.ui.viewmodel.StudentZoneViewModel.MIN_LONG_BREAK_MIN..com.example.ui.viewmodel.StudentZoneViewModel.MAX_LONG_BREAK_MIN)
    }
    assertTrue(defaultState.soundEnabled)
    assertTrue(defaultState.hapticsEnabled)
  }

  @Test
  fun testStudyFeedbackChimesAndMilestones() {
    val focusChime = com.example.util.ChimeSynthesizer.synthesizeCueSamples(
      com.example.util.StudyFeedbackCue.POMODORO_FOCUS_COMPLETE
    )
    val breakChime = com.example.util.ChimeSynthesizer.synthesizeCueSamples(
      com.example.util.StudyFeedbackCue.POMODORO_BREAK_COMPLETE
    )
    val milestoneChime = com.example.util.ChimeSynthesizer.synthesizeCueSamples(
      com.example.util.StudyFeedbackCue.STUDY_MILESTONE
    )
    val tapChime = com.example.util.ChimeSynthesizer.synthesizeCueSamples(
      com.example.util.StudyFeedbackCue.TIMER_ACTION_TAP
    )

    assertTrue("Focus completion chime must contain audio samples", focusChime.size > 5000)
    assertTrue("Break completion chime must contain audio samples", breakChime.size > 4000)
    assertTrue("Milestone chime must contain audio samples", milestoneChime.size > 8000)
    assertEquals("Tap cue should be haptic-only with 0 PCM samples", 0, tapChime.size)
    assertEquals("Chime must start silently to avoid clicks", 0, focusChime.first().toInt())

    val unlocked = mutableSetOf<String>()
    val firstPomodoro = com.example.util.StudyMilestoneEvaluator.evaluatePomodoroMilestones(
      completedFocusSessions = 1,
      totalFocusedMinutes = 25,
      alreadyUnlockedIds = unlocked
    )
    assertEquals("pomodoro_1_first", firstPomodoro?.id)
    unlocked.add(firstPomodoro!!.id)

    val duplicateCheck = com.example.util.StudyMilestoneEvaluator.evaluatePomodoroMilestones(
      completedFocusSessions = 2,
      totalFocusedMinutes = 50,
      alreadyUnlockedIds = unlocked
    )
    assertEquals(null, duplicateCheck)

    val cycleMilestone = com.example.util.StudyMilestoneEvaluator.evaluatePomodoroMilestones(
      completedFocusSessions = 4,
      totalFocusedMinutes = 100,
      alreadyUnlockedIds = unlocked
    )
    assertEquals("pomodoro_4_cycle", cycleMilestone?.id)
    unlocked.add(cycleMilestone!!.id)

    val hourMilestone = com.example.util.StudyMilestoneEvaluator.evaluatePomodoroMilestones(
      completedFocusSessions = 4,
      totalFocusedMinutes = 100,
      alreadyUnlockedIds = unlocked
    )
    assertEquals("focus_60_min", hourMilestone?.id)

    val firstStudy = com.example.util.StudyMilestoneEvaluator.evaluateStudyHistoryMilestone(
      studyHistoryCount = 1,
      alreadyUnlockedIds = unlocked
    )
    assertEquals("study_1_first", firstStudy?.id)

    val fiveNotes = com.example.util.StudyMilestoneEvaluator.evaluateSavedNoteMilestone(
      savedNoteCount = 5,
      alreadyUnlockedIds = unlocked
    )
    assertEquals("notes_5_saved", fiveNotes?.id)
  }

  @Test
  fun testAmbientSoundGeneratorSynthesizesAllTracks() {
    val synth = com.example.util.AmbientAudioSynthesizer(seed = 42)
    assertEquals(4, com.example.util.AmbientTrack.entries.size)
    assertEquals(com.example.util.AmbientTrack.RAIN, com.example.util.AmbientTrack.fromId("unknown_track"))
    assertEquals(com.example.util.AmbientTrack.LOFI_BEATS, com.example.util.AmbientTrack.fromId("lofi_beats"))

    com.example.util.AmbientTrack.entries.forEach { track ->
      synth.reset()
      val samples = synth.nextChunk(
        track = track,
        sampleCount = 4410,
        volume = 0.6f,
        fadeInSamples = 200
      )
      assertEquals(4410, samples.size)
      val peak = samples.maxOf { kotlin.math.abs(it.toInt()) }
      assertTrue("${track.title} must produce audible non-zero samples", peak > 25)
      assertTrue("${track.title} must remain safely bounded below clipping", peak <= Short.MAX_VALUE)

      synth.reset()
      val quietSamples = synth.nextChunk(
        track = track,
        sampleCount = 4410,
        volume = 0.1f,
        fadeInSamples = 200
      )
      val quietPeak = quietSamples.maxOf { kotlin.math.abs(it.toInt()) }
      assertTrue("${track.title} lower volume must yield smaller peak amplitude", quietPeak < peak)
    }

    val defaultPomodoro = com.example.ui.viewmodel.PomodoroUiState()
    assertEquals(com.example.util.AmbientTrack.RAIN, defaultPomodoro.selectedAmbientTrack)
    assertFalse(defaultPomodoro.isAmbientPlaying)
    assertTrue(defaultPomodoro.autoPlayAmbientOnFocus)
  }

  @Test
  fun testFreeModelGatewayCatalogAndHelpers() {
    val freeCatalog = com.example.model.AvailableFreeModelCatalog.freeModels
    assertEquals("FreeModel free catalog must include all 7 verified free APIs", 7, freeCatalog.size)

    val expectedIds = setOf(
      "deepseek-v4.1-flash-1017",
      "gpt-6.2-astra",
      "gpt-6-luna",
      "grok-4.7",
      "claude-haiku-5.5",
      "glm-5.3-flash",
      "qwen3.8-omni-flash"
    )
    assertEquals(expectedIds, freeCatalog.map { it.id }.toSet())
    assertTrue(freeCatalog.all { it.isFreeModelGateway })

    val merged = com.example.model.AvailableAiModels.allModelsWithFreeGateway(
      dynamicFreeModels = listOf(
        com.example.model.AiModelInfo(
          id = "gpt-6.2-astra",
          displayName = "Duplicate",
          provider = "Test",
          description = "Should deduplicate",
          isFreeModelGateway = true
        ),
        com.example.model.AiModelInfo(
          id = "llama-4-maverick",
          displayName = "Llama 4 Maverick",
          provider = "FreeModel • Meta",
          description = "Synced live model",
          isFreeModelGateway = true
        )
      )
    )
    // 3 Firebase AI models + 7 FreeModel built-in models + 1 unique synced model = 11
    assertEquals(11, merged.size)

    val repo = com.example.data.FreeModelApiRepository.Companion
    assertEquals("fm_live_abc123456789", repo.sanitizeKey("FREEMODEL_API_KEY=\"Bearer fm_live_abc123456789\""))
    assertTrue(repo.isValidFreeModelKey("fm_live_abc123456789"))
    assertFalse(repo.isValidFreeModelKey("YOUR_FREEMODEL_API_KEY_HERE"))
    assertFalse(repo.isValidFreeModelKey("sk_wrong_prefix_123456"))

    val payload = repo.buildChatCompletionPayload(
      modelId = "deepseek-v4.1-flash-1017",
      systemInstruction = "Be concise",
      history = listOf(com.example.model.ChatMessage(role = "user", text = "Hi")),
      userPrompt = "Solve 2+2",
      stream = true
    )
    assertTrue(payload.contains("\"model\":\"deepseek-v4.1-flash-1017\""))
    assertTrue(payload.contains("\"stream\":true"))
    assertTrue(payload.contains("Solve 2+2"))

    assertEquals(
      "Hello",
      repo.parseSseDeltaLine("""data: {"choices":[{"delta":{"content":"Hello"}}]}""")
    )
    assertEquals(null, repo.parseSseDeltaLine("data: [DONE]"))
    assertEquals(
      "Answer is 4",
      repo.extractMessageContentFromJson("""{"choices":[{"message":{"content":"Answer is 4"}}]}""")
    )

    val parsedModels = repo.parseModelsListJson(
      """{"data":[{"id":"gpt-6.2-astra","owned_by":"openai"},{"id":"mistral-large-3","owned_by":"mistral"}]}"""
    )
    assertEquals(2, parsedModels.size)
    assertEquals("GPT-6.2 Astra", parsedModels[0].displayName)
    assertEquals("mistral-large-3", parsedModels[1].id)
    assertTrue(parsedModels[1].isFreeModelGateway)
  }

  @Test
  fun testApiKeyQrScannerParserAndVault() {
    val parser = com.example.util.ApiKeyQrParser

    // 1. Direct FreeModel key & Bearer/URL variants
    val directFm = parser.parsePayload("fm_live_9876543210abcdef")
    assertEquals(1, directFm.size)
    assertEquals(com.example.util.ScannedKeyProvider.FREEMODEL, directFm[0].provider)
    assertEquals("fm_liv••••cdef", directFm[0].maskedPreview)

    val urlFm = parser.parsePayload("https://freemodel.in/dashboard/api-keys?api_key=fm_qrurl_abcdef123456")
    assertEquals(1, urlFm.size)
    assertEquals("fm_qrurl_abcdef123456", urlFm[0].key)
    assertEquals(com.example.util.ScannedKeyProvider.FREEMODEL, urlFm[0].provider)

    // 2. Multi-key JSON QR bundle
    val jsonBundle = """
      {
        "FREEMODEL_API_KEY": "fm_bundle_1234567890",
        "HUGGINGFACE_API_TOKEN": "hf_bundle_abcdef123456",
        "OPENROUTER_API_KEY": "sk-or-v1-bundle1234567890abcdef"
      }
    """.trimIndent()
    val bundleResults = parser.parsePayload(jsonBundle)
    assertEquals(3, bundleResults.size)
    assertEquals(com.example.util.ScannedKeyProvider.FREEMODEL, bundleResults[0].provider)
    assertEquals(com.example.util.ScannedKeyProvider.HUGGING_FACE, bundleResults[1].provider)
    assertEquals(com.example.util.ScannedKeyProvider.CUSTOM_THIRD_PARTY, bundleResults[2].provider)
    assertEquals("OpenRouter", bundleResults[2].suggestedServiceName)

    // 3. .env multiline block & placeholder rejection
    val envBlock = """
      POLLINATIONS_API_KEY=sk_live_pollinations12345
      IGNORED_PLACEHOLDER=YOUR_FREEMODEL_API_KEY_HERE
      GROQ_API_KEY=gsk_groq_secret_token_98765
    """.trimIndent()
    val envResults = parser.parsePayload(envBlock)
    assertEquals(2, envResults.size)
    assertEquals(com.example.util.ScannedKeyProvider.POLLINATIONS, envResults[0].provider)
    assertEquals("Groq", envResults[1].suggestedServiceName)

    // 4. CustomApiKeysRepository Moshi round-trip serialization
    val vault = com.example.data.CustomApiKeysRepository
    val sampleEntries = listOf(
      com.example.data.CustomApiKeyEntry(
        id = "openrouter",
        serviceName = "OpenRouter",
        maskedKey = parser.maskSecret("sk-or-v1-sample987654321"),
        secretKey = "sk-or-v1-sample987654321",
        updatedAtMs = 1765584000000L
      )
    )
    val serialized = vault.serializeEntries(sampleEntries)
    val restored = vault.deserializeEntries(serialized)
    assertEquals(1, restored.size)
    assertEquals("openrouter", restored[0].id)
    assertEquals("OpenRouter", restored[0].serviceName)
    assertEquals("sk-or-v1-sample987654321", restored[0].secretKey)
  }

  @Test
  fun testPhoneNumberFormattingAndOtpValidation() {
    val utils = com.example.util.PhoneNumberUtils

    // Standard local number + India dial code + leading trunk 0 stripping
    assertEquals("+919876543210", utils.formatToE164("+91", "98765 43210"))
    assertEquals("+919876543210", utils.formatToE164("+91", "098765-43210"))
    // Explicit E.164 input overrides dropdown dial code
    assertEquals("+14155552671", utils.formatToE164("+91", "+1 (415) 555-2671"))

    // Validation checks
    assertTrue(utils.isValidE164("+919876543210"))
    assertTrue(utils.isValidE164("+14155552671"))
    assertFalse(utils.isValidE164("9876543210"))
    assertFalse(utils.isValidE164("+01234567"))
    assertFalse(utils.isValidE164("+91123"))

    // OTP filtering keeps only up to 6 numeric digits
    assertEquals("123456", utils.filterOtpDigits("12-34 5678"))
    assertEquals("4829", utils.filterOtpDigits("OTP: 4829"))

    // Display formatting
    assertEquals("+91 98765 43210", utils.formatForDisplay("+919876543210"))
    assertEquals("+1 (415) 555-2671", utils.formatForDisplay("+14155552671"))

    // UserWallet carries verified phoneNumber cleanly
    val wallet = UserWallet(
      userId = "uid_phone_1",
      phoneNumber = "+919876543210",
      displayName = "Rahul"
    )
    assertEquals("+919876543210", wallet.phoneNumber)
    assertEquals("", wallet.email)
  }

  @Test
  fun testAdMobTestConfigAndExtraBenefits() {
    assertEquals("ca-app-pub-3940256099942544~3347511713", com.example.ads.AdMobTestConfig.TEST_APP_ID)

    val slots = com.example.ads.AdMobTestConfig.allSlots
    assertEquals(6, slots.size)
    assertEquals(com.example.ads.AdFormat.entries.toSet(), slots.map { it.format }.toSet())
    assertEquals(6, slots.map { it.testUnitId }.toSet().size)
    slots.forEach { slot ->
      assertTrue(
        "Every test unit ID must use official Google sample prefix: ${slot.testUnitId}",
        slot.testUnitId.startsWith("ca-app-pub-3940256099942544/")
      )
    }

    assertEquals(15, com.example.model.AdBenefitPolicy.DAILY_AD_LIMIT)
    assertEquals(15L, com.example.model.AdWatchBenefit.CREDITS_PACK.creditsBonus)
    assertEquals(25L, com.example.model.AdWatchBenefit.MEGA_CREDITS.creditsBonus)
    assertTrue(com.example.model.AdWatchBenefit.MEGA_CREDITS.usesRewardedInterstitial)
    assertEquals(3L, com.example.model.AdWatchBenefit.WATERMARK_FREE_PASS.watermarkFreePassesBonus)
    assertEquals(2L, com.example.model.AdWatchBenefit.FREE_TOOL_PASS.freeToolPassesBonus)

    val m3 = com.example.model.AdBenefitPolicy.milestoneBonusForAdCount(3)
    val m5 = com.example.model.AdBenefitPolicy.milestoneBonusForAdCount(5)
    val m10 = com.example.model.AdBenefitPolicy.milestoneBonusForAdCount(10)
    assertEquals(50L, m3?.bonusCredits)
    assertEquals(100L, m5?.bonusCredits)
    assertEquals(1L, m5?.bonusFreeToolPasses)
    assertEquals(200L, m10?.bonusCredits)
    assertEquals(2L, m10?.bonusFreeToolPasses)
    assertEquals(null, com.example.model.AdBenefitPolicy.milestoneBonusForAdCount(2))

    val walletWithPasses = UserWallet(
      userId = "ad_user_1",
      watermarkFreePasses = 3L,
      freeToolPasses = 2L
    )
    assertEquals(3L, walletWithPasses.watermarkFreePasses)
    assertEquals(2L, walletWithPasses.freeToolPasses)
  }

  @Test
  fun testToolSharedElementMotionKeys() {
    val coreKeys = ToolRegistry.allTools.map {
      com.example.ui.components.ToolSharedElementKey(
        it.id,
        com.example.ui.components.ToolSharedElementPart.CONTAINER
      )
    }.toSet()
    assertEquals(216, coreKeys.size)

    val titleKeys = ToolRegistry.allTools.map {
      com.example.ui.components.ToolSharedElementKey(
        it.id,
        com.example.ui.components.ToolSharedElementPart.TITLE
      )
    }.toSet()
    assertEquals(216, titleKeys.size)
    assertTrue(coreKeys.intersect(titleKeys).isEmpty())

    val studentKeys = com.example.data.StudentToolRegistry.allTools.map {
      com.example.ui.components.ToolSharedElementKey(
        "student_${it.id}",
        com.example.ui.components.ToolSharedElementPart.CONTAINER
      )
    }.toSet()
    assertEquals(55, studentKeys.size)
    assertTrue(coreKeys.intersect(studentKeys).isEmpty())
  }

  @Test
  fun testCreditBalanceAndAdIntegrationInToolRunners() {
    val userWallet = UserWallet(
      userId = "runner_user",
      creditsBalance = 50L,
      freeToolPasses = 3L,
      watermarkFreePasses = 2L,
      adsWatchedToday = 4L
    )
    assertEquals(50L, userWallet.creditsBalance)
    assertEquals(3L, userWallet.freeToolPasses)
    assertEquals(2L, userWallet.watermarkFreePasses)
    assertEquals(4L, userWallet.adsWatchedToday)

    val nextMilestone = com.example.model.AdBenefitPolicy.milestoneBonusForAdCount(5)
    org.junit.Assert.assertNotNull(nextMilestone)
    assertEquals(100L, nextMilestone?.bonusCredits)
    assertEquals(1L, nextMilestone?.bonusFreeToolPasses)

    assertTrue(userWallet.adsWatchedToday < com.example.model.AdBenefitPolicy.DAILY_AD_LIMIT)
  }

  @Test
  fun testUnityAdsConfigAndBannerPlacement() {
    assertEquals("800527232", com.example.ads.UnityAdsConfig.GAME_ID)
    assertEquals("BP_Banner_Android", com.example.ads.UnityAdsConfig.BANNER_PLACEMENT_ID)
    assertEquals("13470015181789", com.example.ads.UnityAdsConfig.ORGANIZATION_CORE_ID)
    assertEquals("BP_Interstitial_Android", com.example.ads.UnityAdsConfig.INTERSTITIAL_PLACEMENT_ID)
    assertEquals("BP_Rewarded_Android", com.example.ads.UnityAdsConfig.REWARDED_PLACEMENT_ID)
    assertFalse(com.example.ads.UnityAdsConfig.isTestMode)

    // BP_* placements are Header Bidding units — standalone load without adMarkup & objectId must be blocked
    assertTrue(com.example.ads.UnityAdsConfig.isHeaderBiddingPlacement("BP_Rewarded_Android"))
    assertTrue(com.example.ads.UnityAdsConfig.isHeaderBiddingPlacement("BP_Interstitial_Android"))
    assertTrue(com.example.ads.UnityAdsConfig.isHeaderBiddingPlacement("BP_Banner_Android"))
    assertFalse(com.example.ads.UnityAdsConfig.supportsDirectLoad("BP_Rewarded_Android"))
    assertTrue(com.example.ads.UnityAdsConfig.supportsDirectLoad("BP_Rewarded_Android", adMarkup = "markup_123", objectId = "obj_456"))
    assertTrue(com.example.ads.UnityAdsConfig.supportsDirectLoad("Rewarded_Android"))
  }

  @Test
  fun testAdFreePremiumAndCreditUnlockEntitlements() {
    val nowMs = 1_765_584_000_000L
    val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L

    // Import helpers explicitly
    assertEquals(150L, com.example.model.AdFreeOption.SEVEN_DAYS.creditCost)
    assertEquals(500L, com.example.model.AdFreeOption.LIFETIME.creditCost)

    // Null wallet while loading does not flash banner ads
    val nullWallet: UserWallet? = null
    assertFalse(nullWallet.hasAdFreeAccess(nowMs))
    assertFalse(nullWallet.shouldShowBannerAds(nowMs))

    // Free wallet without unlock sees banner ads
    val freeWallet = UserWallet(userId = "free_1", planId = SubscriptionTier.FREE.id)
    assertFalse(freeWallet.hasAdFreeAccess(nowMs))
    assertTrue(freeWallet.shouldShowBannerAds(nowMs))

    // All Pro tiers automatically remove banner ads
    SubscriptionTier.entries.filter { it.isPro }.forEach { proTier ->
      val proWallet = UserWallet(userId = "pro_${proTier.id}", planId = proTier.id)
      assertTrue("${proTier.displayName} must remove banner ads", proWallet.hasAdFreeAccess(nowMs))
      assertFalse("${proTier.displayName} must hide banners", proWallet.shouldShowBannerAds(nowMs))
    }

    // Owner always ad-free
    val ownerWallet = freeWallet.copy(isOwner = true)
    assertTrue(ownerWallet.hasAdFreeAccess(nowMs))
    assertFalse(ownerWallet.shouldShowBannerAds(nowMs))

    // Active 7-day credit pass removes ads until expiry
    val activePassWallet = freeWallet.copy(adsRemovedUntilMs = nowMs + sevenDaysMs)
    assertTrue(activePassWallet.hasAdFreeAccess(nowMs))
    assertFalse(activePassWallet.shouldShowBannerAds(nowMs))
    assertTrue(activePassWallet.adFreeStatusLabel(nowMs).contains("7d left"))

    // Expired 7-day pass shows banner ads again
    assertFalse(activePassWallet.hasAdFreeAccess(nowMs + sevenDaysMs + 1L))
    assertTrue(activePassWallet.shouldShowBannerAds(nowMs + sevenDaysMs + 1L))

    // Lifetime credit unlock permanently removes banner ads
    val lifetimeWallet = freeWallet.copy(adsRemoved = true)
    assertTrue(lifetimeWallet.hasAdFreeAccess(nowMs + sevenDaysMs * 100L))
    assertFalse(lifetimeWallet.shouldShowBannerAds(nowMs + sevenDaysMs * 100L))
    assertEquals("Lifetime Ad-Free Unlocked", lifetimeWallet.adFreeStatusLabel(nowMs))
  }

  @Test
  fun testDailyCheckInStreakRewardsAndResetLogic() {
    val policy = com.example.model.StreakRewardPolicy
    val today = "2026-12-13"
    val yesterday = "2026-12-12"
    val twoDaysAgo = "2026-12-11"

    // 1. Escalating consecutive rewards for Days 1..7 (+1 Free Tool Pass on Day 7)
    val expectedCredits = listOf(5L, 10L, 15L, 20L, 25L, 35L, 50L)
    expectedCredits.forEachIndexed { idx, credits ->
      val day = (idx + 1).toLong()
      val reward = policy.rewardForStreakDay(day)
      assertEquals("Day $day credits mismatch", credits, reward.credits)
      assertEquals(if (day == 7L) 1L else 0L, reward.freeToolPasses)
    }

    // Week 2 loyalty bonus (+5 per completed week)
    assertEquals(10L, policy.rewardForStreakDay(8L).credits) // 5 + 5
    assertEquals(55L, policy.rewardForStreakDay(14L).credits) // 50 + 5

    // 2. First check-in starts at Day 1
    assertEquals(1L, policy.resolveNextStreakDay(0L, "", today, yesterday))

    // 3. Consecutive day increments streak
    assertEquals(4L, policy.resolveNextStreakDay(3L, yesterday, today, yesterday))

    // 4. Same-day reopen returns null (prevents duplicate claims)
    assertEquals(null, policy.resolveNextStreakDay(4L, today, today, yesterday))

    // 5. Missed day resets streak back to Day 1
    assertEquals(1L, policy.resolveNextStreakDay(6L, twoDaysAgo, today, yesterday))

    // 6. Effective streak & next claimable preview helpers
    val activeWallet = UserWallet(userId = "s1", streakCount = 3L, lastCheckInDate = yesterday)
    assertFalse(policy.hasCheckedInToday(activeWallet, today))
    assertEquals(3L, policy.effectiveStreakCount(activeWallet, today, yesterday))
    assertEquals(4L, policy.nextClaimableDay(activeWallet, today, yesterday))

    val claimedTodayWallet = activeWallet.copy(streakCount = 4L, lastCheckInDate = today)
    assertTrue(policy.hasCheckedInToday(claimedTodayWallet, today))
    assertEquals(4L, policy.effectiveStreakCount(claimedTodayWallet, today, yesterday))
    assertEquals(5L, policy.nextClaimableDay(claimedTodayWallet, today, yesterday))

    val brokenWallet = activeWallet.copy(streakCount = 5L, lastCheckInDate = twoDaysAgo)
    assertEquals(0L, policy.effectiveStreakCount(brokenWallet, today, yesterday))
    assertEquals(1L, policy.nextClaimableDay(brokenWallet, today, yesterday))
  }

  @Test
  fun testUnifiedUnityAndAdMobInventoryStateAndReadiness() {
    val unityInitial = com.example.ads.UnityAdsManager.inventoryState.value
    assertEquals(3, unityInitial.totalSlotsCount)
    assertEquals(
      setOf("BP_Banner_Android", "BP_Interstitial_Android", "BP_Rewarded_Android"),
      unityInitial.slots.values.map { it.placementId }.toSet()
    )

    val simulatedUnity = unityInitial.copy(
      sdkInitialized = true,
      slots = unityInitial.slots.mapValues { (fmt, slot) ->
        if (fmt == com.example.ads.UnityPlacementFormat.BANNER || fmt == com.example.ads.UnityPlacementFormat.REWARDED) {
          slot.copy(status = com.example.ads.AdLoadStatus.READY)
        } else {
          slot
        }
      }
    )
    assertEquals(2, simulatedUnity.readyCount)
    assertEquals(66, simulatedUnity.fullyLoadedPercent)

    val admobInitial = com.example.ads.AdMobManager.inventoryState.value
    assertEquals(6, admobInitial.totalSlotsCount)
    assertFalse(com.example.ads.AdMobManager.isRewardedReady())
    assertFalse(com.example.ads.AdMobManager.isRewardedInterstitialReady())
    assertFalse(com.example.ads.AdMobManager.isInterstitialReady())
  }

  @Test
  fun testRewardedAdCreditBreakdownAndCoordinator() {
    val policy = com.example.model.AdBenefitPolicy
    val today = "2026-12-13"
    val yesterday = "2026-12-12"

    // 1. Rollover resets previous day's watched ad count to 0
    assertEquals(0, policy.effectiveAdsWatchedToday(15L, yesterday, today))
    assertEquals(15, policy.remainingAdsToday(15L, yesterday, today))
    assertEquals(11, policy.remainingAdsToday(4L, today, today))

    // 2. Standard rewarded ad adds +15 free AI credits
    val standard = policy.computeAdRewardBreakdown(
      currentAdsToday = 0,
      benefit = com.example.model.AdWatchBenefit.CREDITS_PACK,
      previousBalance = 50L,
      adNetworkSource = "AdMob Rewarded"
    )
    org.junit.Assert.assertNotNull(standard)
    assertEquals(15L, standard?.baseCreditsAwarded)
    assertEquals(0L, standard?.milestoneCreditsAwarded)
    assertEquals(15L, standard?.totalCreditsAwarded)
    assertEquals(65L, standard?.newBalance)
    assertEquals(1, standard?.adsWatchedToday)
    assertEquals("AdMob Rewarded", standard?.adNetworkSource)

    // 3. 3rd ad unlocks +50 milestone bonus credits on top of +25 Mega Boost = +75 total
    val milestone3 = policy.computeAdRewardBreakdown(
      currentAdsToday = 2,
      benefit = com.example.model.AdWatchBenefit.MEGA_CREDITS,
      previousBalance = 100L,
      adNetworkSource = "Unity Rewarded"
    )
    org.junit.Assert.assertNotNull(milestone3)
    assertEquals(25L, milestone3?.baseCreditsAwarded)
    assertEquals(50L, milestone3?.milestoneCreditsAwarded)
    assertEquals(75L, milestone3?.totalCreditsAwarded)
    assertEquals(175L, milestone3?.newBalance)
    assertEquals(3, milestone3?.adsWatchedToday)

    // 4. 5th ad unlocks +100 bonus credits and +1 free tool pass
    val milestone5 = policy.computeAdRewardBreakdown(
      currentAdsToday = 4,
      benefit = com.example.model.AdWatchBenefit.CREDITS_PACK,
      previousBalance = 200L
    )
    assertEquals(115L, milestone5?.totalCreditsAwarded)
    assertEquals(1L, milestone5?.freeToolPassesAwarded)
    assertEquals(315L, milestone5?.newBalance)

    // 5. Daily cap blocks claim after 15 ads
    val capped = policy.computeAdRewardBreakdown(
      currentAdsToday = policy.DAILY_AD_LIMIT,
      benefit = com.example.model.AdWatchBenefit.CREDITS_PACK,
      previousBalance = 500L
    )
    assertEquals(null, capped)

    // 6. Coordinator initial state safe in JVM tests
    assertFalse(com.example.ads.RewardedAdCoordinator.isPreparing.value)
    assertFalse(com.example.ads.RewardedAdCoordinator.hasAnyRewardedAdReady())
    assertEquals(null, com.example.ads.RewardedAdCoordinator.pickReadyProvider(false))
  }

  @Test
  fun testStudioAudioAndHapticFeedbackForRewardsAndAiTools() {
    val rewardCues = listOf(
      com.example.util.StudyFeedbackCue.CREDITS_EARNED,
      com.example.util.StudyFeedbackCue.DAILY_STREAK_CLAIMED,
      com.example.util.StudyFeedbackCue.AI_TOOL_SUCCESS
    )

    val maxSubtleAmplitude = (Short.MAX_VALUE * 0.45).toInt()
    rewardCues.forEach { cue ->
      val samples = com.example.util.ChimeSynthesizer.synthesizeCueSamples(cue)
      assertTrue("Synthesized chime for $cue must contain audio samples", samples.size > 4000)
      assertEquals("Chime for $cue must start at zero amplitude", 0, samples.first().toInt())

      var peak = 0
      for (s in samples) {
        val absVal = kotlin.math.abs(s.toInt())
        if (absVal > peak) peak = absVal
      }
      assertTrue("Chime for $cue should be audible (> 500)", peak > 500)
      assertTrue("Chime for $cue must stay subtle (<= $maxSubtleAmplitude, got $peak)", peak <= maxSubtleAmplitude)
    }

    val subtleUiAndTimerCues = listOf(
      com.example.util.StudyFeedbackCue.TOOL_OPEN,
      com.example.util.StudyFeedbackCue.BUTTON_CLICK,
      com.example.util.StudyFeedbackCue.TIMER_COUNTDOWN_TICK
    )
    subtleUiAndTimerCues.forEach { cue ->
      val samples = com.example.util.ChimeSynthesizer.synthesizeCueSamples(cue)
      assertTrue("Synthesized sound for $cue must contain PCM samples", samples.size >= 500)
      assertEquals("Sound for $cue must start at zero amplitude to avoid speaker pops", 0, samples.first().toInt())

      var peak = 0
      for (s in samples) {
        val absVal = kotlin.math.abs(s.toInt())
        if (absVal > peak) peak = absVal
      }
      assertTrue("Sound for $cue must be audible (> 400)", peak > 400)
      assertTrue("Sound for $cue must remain subtle (<= $maxSubtleAmplitude, got $peak)", peak <= maxSubtleAmplitude)
      // Cached PCM buffer should return identical sample data
      assertTrue(samples.contentEquals(com.example.util.ChimeSynthesizer.synthesizeCueSamples(cue)))
    }

    // All cues have valid matching haptic timing & amplitude arrays
    com.example.util.StudyFeedbackCue.entries.forEach { cue ->
      val pattern = com.example.util.HapticPatternCatalog.patternFor(cue)
      assertEquals(
        "Haptic timings and amplitudes must match length for $cue",
        pattern.timingsMs.size,
        pattern.amplitudes.size
      )
      assertTrue("Haptic timings must have at least 2 entries for $cue", pattern.timingsMs.size >= 2)
      assertTrue(
        "Haptic amplitudes must be within 0..255 for $cue",
        pattern.amplitudes.all { it in 0..255 }
      )
    }
  }

  @Test
  fun testCustomAestheticModesAndAccentPalettes() {
    assertEquals(5, com.example.ui.theme.AestheticMode.entries.size)
    assertEquals(6, com.example.ui.theme.ThemeAccentOptions.size)

    com.example.ui.theme.AestheticMode.entries.forEach { mode ->
      assertTrue(mode.id.isNotBlank())
      assertTrue(mode.label.isNotBlank())
    }

    com.example.ui.theme.ThemeAccentOptions.forEach { accent ->
      assertTrue(accent.id.isNotBlank())
      assertTrue(accent.label.isNotBlank())
    }
  }
}
