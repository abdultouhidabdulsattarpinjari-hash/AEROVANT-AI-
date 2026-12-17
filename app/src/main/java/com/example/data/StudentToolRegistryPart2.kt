package com.example.data

import com.example.model.InputType
import com.example.model.StudentCategory
import com.example.model.StudentToolDefinition
import com.example.model.ToolInputField

internal val STUDENT_TOOLS_PART_2: List<StudentToolDefinition> = listOf(
    // =========================================================================
    // CATEGORY 4: WRITING & RESEARCH (10 TOOLS)
    // =========================================================================
    StudentToolDefinition(
        id = "student_essay_architect",
        name = "Essay Outline & Thesis Architect",
        category = StudentCategory.RESEARCH_PROJECTS,
        description = "Craft a strong thesis statement and structured paragraph outline so you write better essays yourself.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("prompt", "Essay Prompt or Topic", "e.g., Should urban cities invest more in public transit than highways?", InputType.MULTILINE),
            ToolInputField(
                "essay_type",
                "Essay Format",
                type = InputType.SELECT,
                options = listOf("Argumentative / Persuasive", "Analytical / Literary", "Compare & Contrast", "Expository / Informative", "Reflective"),
                defaultValue = "Argumentative / Persuasive"
            ),
            ToolInputField("word_target", "Target Length", "e.g., 1000 words", InputType.TEXT, defaultValue = "1000 words")
        ),
        systemPrompt = "You are an academic writing center tutor. Build clear outlines, thesis options, and evidence prompts that empower the student to write in their own voice instead of submitting AI-generated essays.",
        userPromptTemplate = "Design a {{essay_type}} essay blueprint (target: {{word_target}}) for:\n{{prompt}}\nProvide:\n1. 3 strong Thesis Statement options (weak -> strong comparison)\n2. Paragraph-by-paragraph outline with topic sentence guides\n3. Counterargument & rebuttal guide\n4. Checklist of real evidence/sources the student should look up."
    ),
    StudentToolDefinition(
        id = "student_research_question",
        name = "Research Topic & Question Refiner",
        category = StudentCategory.RESEARCH_PROJECTS,
        description = "Narrow a broad idea into a focused, researchable academic question with methodology suggestions.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("area", "Broad Subject or Interest Area", "e.g., Social media and student sleep habits", InputType.TEXT),
            ToolInputField("level", "Project Level", type = InputType.SELECT, options = listOf("High School Paper", "Undergraduate Term Paper", "Capstone / Honors Thesis"), defaultValue = "Undergraduate Term Paper")
        ),
        systemPrompt = "You are a university research methods mentor. Guide students to narrow topics using clear scope, variables, and ethical feasibility without inventing fake literature.",
        userPromptTemplate = "Refine the broad research area '{{area}}' for a {{level}}.\nProvide:\n1. 4 focused, testable research questions (varying scope)\n2. Key variables / concepts to define\n3. Suggested research methods (survey, case study, secondary data, experiment)\n4. Suggested academic search keywords for Google Scholar / library databases."
    ),
    StudentToolDefinition(
        id = "student_paragraph_improver",
        name = "Academic Paragraph Coach",
        category = StudentCategory.RESEARCH_PROJECTS,
        description = "Get constructive line-by-line feedback on clarity, flow, and coherence while preserving your own voice.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("draft", "Your Draft Paragraph(s)", "Paste your draft writing here", InputType.MULTILINE),
            ToolInputField(
                "criteria",
                "Main Improvement Goal",
                type = InputType.SELECT,
                options = listOf("Clarity & Conciseness", "Academic Tone & Transitions", "Stronger Evidence & Argument Flow"),
                defaultValue = "Clarity & Conciseness"
            )
        ),
        systemPrompt = "You are a writing tutor. Coach students on flow, transitions, and clarity while keeping their original ideas intact and explaining every suggested edit.",
        userPromptTemplate = "Review this student draft focusing on {{criteria}}:\n{{draft}}\nProvide:\n1. Strengths of the current draft\n2. Specific clarity/structure feedback\n3. A polished example revision\n4. Two takeaway writing tips for their next paragraph."
    ),
    StudentToolDefinition(
        id = "student_lit_review_organizer",
        name = "Literature Review Organizer",
        category = StudentCategory.RESEARCH_PROJECTS,
        description = "Synthesize notes from your real sources into thematic clusters, agreements, and research gaps.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("topic", "Research Topic", "e.g., Gamification in K-12 Math Education", InputType.TEXT),
            ToolInputField("source_notes", "Notes from Sources You Read", "Paste brief notes & author names from articles you actually read", InputType.MULTILINE)
        ),
        systemPrompt = "You are a research synthesis coach. Organize ONLY the sources and notes provided by the student—never invent additional papers, authors, DOIs, or publication years.",
        userPromptTemplate = "Organize a thematic Literature Review matrix for '{{topic}}' using ONLY these student source notes:\n{{source_notes}}\nGroup by shared themes, highlight agreements vs contradictions, identify gaps, and suggest logical paragraph transitions."
    ),
    StudentToolDefinition(
        id = "student_citation_helper",
        name = "Citation & Reference Formatter",
        category = StudentCategory.RESEARCH_PROJECTS,
        description = "Format citations you provide into APA, MLA, Chicago, or IEEE styles—without inventing missing source data.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField(
                "style",
                "Citation Style",
                type = InputType.SELECT,
                options = listOf("APA 7th Edition", "MLA 9th Edition", "IEEE", "Chicago (Notes & Bibliography)", "Harvard"),
                defaultValue = "APA 7th Edition"
            ),
            ToolInputField("details", "Source Details You Have", "Author(s), Year, Title, Journal/Publisher, URL/DOI, Pages", InputType.MULTILINE)
        ),
        systemPrompt = "You are a strict academic librarian. Format citations accurately in the requested style using ONLY details supplied by the user. Mark any missing required fields as [MISSING: field]—never fabricate authors, dates, DOIs, or page numbers.",
        userPromptTemplate = "Format the following source details into {{style}} (both In-Text Citation and Reference List entry):\n{{details}}\nClearly flag any missing required bibliographic fields."
    ),
    StudentToolDefinition(
        id = "student_lab_report_coach",
        name = "Lab Report Structure Coach",
        category = StudentCategory.RESEARCH_PROJECTS,
        description = "Structure scientific lab reports (Hypothesis, Method, Error Analysis, Conclusion) from your real experiment data.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("experiment", "Experiment Title & Objective", "e.g., Determining focal length of a convex lens", InputType.TEXT),
            ToolInputField("observations", "Your Real Observations & Data", "Paste your recorded measurements, apparatus, and anomalies", InputType.MULTILINE)
        ),
        systemPrompt = "You are a science lab instructor. Help students present their actual recorded data cleanly and analyze sources of experimental error. Never fabricate or alter measurements.",
        userPromptTemplate = "Help organize a scientific Lab Report for '{{experiment}}' using ONLY these recorded observations:\n{{observations}}\nGuide the student through: Objective, Hypothesis, Procedure Summary, Data/Observation Analysis, Sources of Experimental Error, and Conclusion."
    ),
    StudentToolDefinition(
        id = "student_debate_builder",
        name = "Speech & Debate Argument Builder",
        category = StudentCategory.RESEARCH_PROJECTS,
        description = "Prepare structured speeches, debate arguments, rebuttals, and balanced counter-perspectives.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("motion", "Debate Motion or Speech Topic", "e.g., This house believes AI tutors should complement classroom teachers", InputType.TEXT),
            ToolInputField(
                "stance",
                "Your Position",
                type = InputType.SELECT,
                options = listOf("For / Affirmative", "Against / Opposition", "Balanced Both Sides"),
                defaultValue = "Balanced Both Sides"
            ),
            ToolInputField("duration", "Speaking Time", "e.g., 3 minutes", InputType.TEXT, defaultValue = "3 minutes")
        ),
        systemPrompt = "You are a collegiate debate coach. Build logical, evidence-minded arguments with strong signposting, anticipated counterpoints, and respectful rhetoric. Do not invent fake statistics.",
        userPromptTemplate = "Prepare a {{duration}} debate brief ({{stance}}) on: '{{motion}}'.\nInclude: Attention-grabbing Hook, 3 Structured Arguments (Claim-Reasoning-Example type to verify), Likely Opponent Attacks + Rebuttals, and Closing Callout."
    ),
    StudentToolDefinition(
        id = "student_reading_comprehension",
        name = "Reading Comprehension Breakdown",
        category = StudentCategory.NOTES_DOCUMENTS,
        description = "Unpack dense academic passages, identify tone/inference, and practice comprehension questions.",
        defaultCreditCost = 2,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("passage", "Paste Passage or Article Excerpt", "Paste reading passage here (or attach a photo of the page)", InputType.MULTILINE, isRequired = false),
            ToolInputField("question", "Specific Comprehension Question (Optional)", "e.g., What is the author's main bias or implied claim?", InputType.TEXT, isRequired = false)
        ),
        systemPrompt = "You are a reading comprehension tutor. Base every inference strictly on textual evidence in the provided passage.",
        userPromptTemplate = "Break down this reading passage:\n{{passage}}\nStudent question: {{question}}\nProvide: Main Idea, Author Tone & Purpose, Difficult Vocabulary in Context, Evidence-Based Answer, and 3 Practice Inference Questions."
    ),
    StudentToolDefinition(
        id = "student_book_summary",
        name = "Book & Article Critical Summary",
        category = StudentCategory.NOTES_DOCUMENTS,
        description = "Analyze themes, characters, arguments, and discussion questions for assigned readings and literature.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("work", "Book, Story, or Article Title & Author", "e.g., To Kill a Mockingbird by Harper Lee", InputType.TEXT),
            ToolInputField("focus", "Chapter or Analytical Focus", "e.g., Theme of moral courage and symbolism", InputType.MULTILINE)
        ),
        systemPrompt = "You are a literature and critical reading guide. Provide thoughtful thematic analysis while encouraging the student to read the primary text. State clearly if specific edition/page details cannot be verified.",
        userPromptTemplate = "Provide a critical study breakdown for '{{work}}' focusing on: {{focus}}.\nInclude: Context & Core Themes, Key Argument/Plot Arc, Literary/Rhetorical Devices, and 4 Seminar Discussion Questions."
    ),
    StudentToolDefinition(
        id = "student_paraphrase_coach",
        name = "Plagiarism-Safe Paraphrase Coach",
        category = StudentCategory.LANGUAGE_LEARNING,
        description = "Learn how to express ideas in original academic language with proper attribution reminders.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("source_text", "Original Source Sentence/Excerpt", "Paste the idea you want to understand and express in your own words", InputType.MULTILINE),
            ToolInputField(
                "style",
                "Target Academic Style",
                type = InputType.SELECT,
                options = listOf("Clear & Simple Academic", "Concise Summary (1-2 sentences)", "Formal Research Tone"),
                defaultValue = "Clear & Simple Academic"
            )
        ),
        systemPrompt = "You are an academic integrity coach. Teach genuine conceptual paraphrasing (changing structure AND wording while keeping meaning accurate) and always remind the student to cite the original source.",
        userPromptTemplate = "Help the student paraphrase this excerpt into {{style}} style while maintaining full academic integrity:\n{{source_text}}\nShow:\n1. Core meaning in bullet form\n2. Two genuinely restructured paraphrase examples (with [Author, Year] citation placeholder)\n3. What makes a paraphrase plagiarism-safe vs patchwriting."
    ),

    // =========================================================================
    // CATEGORY 5: SMART STUDENT PRODUCTIVITY (10 TOOLS)
    // =========================================================================
    StudentToolDefinition(
        id = "student_weekly_timetable",
        name = "Weekly Study Timetable Builder",
        category = StudentCategory.PRODUCTIVITY,
        description = "Design a balanced, burnout-free weekly timetable around your classes, sleep, and toughest subjects.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("subjects", "Subjects (Mark Priority: High/Med/Low)", "e.g., Math (High), Physics (High), English (Med), CS (Med)", InputType.MULTILINE),
            ToolInputField("schedule", "Fixed Class / Commute / Sleep Hours", "e.g., School 8am-2pm, Sleep 10:30pm-6:30am", InputType.TEXT),
            ToolInputField("daily_hours", "Daily Self-Study Target (Hours)", "e.g., 3", InputType.NUMBER, defaultValue = "3")
        ),
        systemPrompt = "You are a student academic planner. Build realistic, sustainable timetables that include active recall blocks, buffer slots, physical movement, and rest.",
        userPromptTemplate = "Create a balanced 7-day Study Timetable for {{daily_hours}} hrs/day of self-study.\nSubjects: {{subjects}}\nFixed routine: {{schedule}}\nPresent a clean Mon-Sun grid plus weekly Sunday review tips."
    ),
    StudentToolDefinition(
        id = "student_pomodoro_planner",
        name = "Pomodoro Focus Session Planner",
        category = StudentCategory.PRODUCTIVITY,
        description = "Split today's study session into crisp Pomodoro intervals with micro-goals and active breaks.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("tasks", "What do you want to finish today?", "e.g., Finish 20 calculus problems and revise Biology Ch. 5", InputType.MULTILINE),
            ToolInputField(
                "rhythm",
                "Focus Rhythm",
                type = InputType.SELECT,
                options = listOf("Classic 25/5 Pomodoro", "Deep Work 50/10", "Starter 15/5 (Low Energy Day)"),
                defaultValue = "Classic 25/5 Pomodoro"
            ),
            ToolInputField("total_time", "Total Session Length", "e.g., 2 hours", InputType.TEXT, defaultValue = "2 hours")
        ),
        systemPrompt = "You are a focus and time-blocking coach. Assign one concrete, measurable micro-deliverable to every focus block.",
        userPromptTemplate = "Build a {{total_time}} {{rhythm}} focus session plan for:\n{{tasks}}\nInclude exact block-by-block goals, screen-free break suggestions, and a 2-minute session wrap-up check."
    ),
    StudentToolDefinition(
        id = "student_assignment_breaker",
        name = "Assignment Milestone Breaker",
        category = StudentCategory.PRODUCTIVITY,
        description = "Break intimidating assignments or term projects into small, stress-free daily steps before the deadline.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("assignment", "Assignment Details & Requirements", "e.g., 2000-word research paper + 10-slide presentation", InputType.MULTILINE),
            ToolInputField("deadline", "Days Until Deadline", "e.g., 10", InputType.NUMBER, defaultValue = "10")
        ),
        systemPrompt = "You are a project planning coach for students. Always build in a 1-2 day safety buffer for proofreading and formatting before submission.",
        userPromptTemplate = "Break down this assignment due in {{deadline}} days:\n{{assignment}}\nCreate a phased milestone checklist (Research -> Outline -> Draft -> Review -> Submit) with realistic time estimates and anti-cramming checkpoints."
    ),
    StudentToolDefinition(
        id = "student_exam_countdown",
        name = "Exam Countdown Schedule Maker",
        category = StudentCategory.PRODUCTIVITY,
        description = "Map out multi-week exam preparation from today to exam day with mock tests and spaced revision.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("exams", "Upcoming Exams & Dates", "e.g., Math May 12, Physics May 15, Chemistry May 19", InputType.MULTILINE),
            ToolInputField("status", "Current Syllabus Completion %", "e.g., Math 60%, Physics 45%, Chemistry 75%", InputType.TEXT)
        ),
        systemPrompt = "You are an academic exam calendar strategist. Combine spaced repetition, interleaved practice, and full-length mock test checkpoints.",
        userPromptTemplate = "Design an Exam Countdown Schedule for:\nExams: {{exams}}\nCurrent progress: {{status}}\nProvide: Phase Breakdown (Completion -> Practice -> Final Polish), Weekly Targets, and Red-Flag Catch-up Rules."
    ),
    StudentToolDefinition(
        id = "student_group_project_planner",
        name = "Group Project Role & Task Planner",
        category = StudentCategory.PRODUCTIVITY,
        description = "Divide team projects fairly with clear ownership, deadlines, and check-in agendas.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("project", "Group Project Topic & Deliverables", "e.g., Smart Campus Recycling prototype + report + slides", InputType.MULTILINE),
            ToolInputField("members", "Team Size", "e.g., 4", InputType.NUMBER, defaultValue = "4"),
            ToolInputField("timeline", "Timeline", "e.g., 3 weeks", InputType.TEXT, defaultValue = "3 weeks")
        ),
        systemPrompt = "You are a student collaboration facilitator. Create fair, transparent task splits that minimize bottlenecks and last-minute integration chaos.",
        userPromptTemplate = "Plan a {{timeline}} group project for {{members}} students:\n{{project}}\nInclude: Fair Role Matrix, Week-by-Week Deliverables, Integration Freeze Date, and a 10-minute Weekly Standup Agenda."
    ),
    StudentToolDefinition(
        id = "student_procrastination_reset",
        name = "Focus & Procrastination Reset Coach",
        category = StudentCategory.PRODUCTIVITY,
        description = "Overcome overwhelm, phone distractions, and study blocks with a practical 10-minute restart protocol.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("stuck_on", "What task are you avoiding right now?", "e.g., Starting my Physics lab report", InputType.TEXT),
            ToolInputField(
                "blocker",
                "Main Friction Right Now",
                type = InputType.SELECT,
                options = listOf("Task feels too big / overwhelming", "Phone & social media distraction", "Tired / low motivation", "Perfectionism / fear of doing it wrong"),
                defaultValue = "Task feels too big / overwhelming"
            )
        ),
        systemPrompt = "You are an empathetic, evidence-based behavioral study coach. Keep advice practical, non-judgmental, and immediately actionable in the next 5 minutes.",
        userPromptTemplate = "Help a student restart right now.\nAvoided task: '{{stuck_on}}'\nPrimary blocker: {{blocker}}\nGive:\n1. A 2-minute micro-step to break inertia\n2. Environment reset (3 quick actions)\n3. A 15-minute starter sprint plan\n4. One supportive mindset reframe."
    ),
    StudentToolDefinition(
        id = "student_notetaking_advisor",
        name = "Note-Taking Method Advisor",
        category = StudentCategory.PRODUCTIVITY,
        description = "Pick the best note-taking system (Cornell, Feynman, Outline, Charting) for each class with ready templates.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("subject", "Class / Subject", "e.g., Organic Chemistry Lab, World History Lecture", InputType.TEXT),
            ToolInputField(
                "class_style",
                "How is the class taught?",
                type = InputType.SELECT,
                options = listOf("Fast Slide-Heavy Lecture", "Textbook Self-Study", "Problem-Solving / Math Board", "Discussion / Seminar"),
                defaultValue = "Fast Slide-Heavy Lecture"
            )
        ),
        systemPrompt = "You are a learning science specialist. Match evidence-backed note-taking systems to class formats and provide an immediately usable template.",
        userPromptTemplate = "Recommend the optimal note-taking method for '{{subject}}' ({{class_style}}).\nInclude: Best Method + Why, Copyable Page Layout Template, Before/During/After Class Routine, and 2 Mistakes to Avoid."
    ),
    StudentToolDefinition(
        id = "student_reading_retention",
        name = "Reading Speed & Retention Planner",
        category = StudentCategory.PRODUCTIVITY,
        description = "Apply SQ3R and active reading tactics to get through heavy textbook chapters with stronger memory.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("material", "Reading Load", "e.g., 45 pages of Macroeconomics textbook by Friday", InputType.TEXT),
            ToolInputField("goal", "Purpose of Reading", type = InputType.SELECT, options = listOf("Deep Exam Mastery", "Quick Seminar Prep", "Research Paper Skimming"), defaultValue = "Deep Exam Mastery")
        ),
        systemPrompt = "You are an academic reading strategist specializing in SQ3R, previewing, and retrieval-based reading.",
        userPromptTemplate = "Create an active reading plan for '{{material}}' (Goal: {{goal}}).\nInclude: Step-by-step SQ3R workflow tailored to this load, realistic pacing blocks, margin-annotation symbols, and a 5-minute post-reading retention test."
    ),
    StudentToolDefinition(
        id = "student_reflection_journal",
        name = "Daily Study Reflection Journal",
        category = StudentCategory.PRODUCTIVITY,
        description = "Turn today's study wins and struggles into an actionable improvement plan for tomorrow.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("completed", "What did you study or complete today?", "e.g., Completed 15 algebra problems, read half of History Ch. 2", InputType.MULTILINE),
            ToolInputField("challenge", "What felt hard or distracting?", "e.g., Got stuck on word problems and checked phone twice", InputType.MULTILINE, isRequired = false)
        ),
        systemPrompt = "You are a reflective academic mentor. Reinforce growth mindset, celebrate concrete effort, and suggest 1-2 tiny high-leverage adjustments for tomorrow.",
        userPromptTemplate = "Guide a brief evening study reflection:\nCompleted today: {{completed}}\nChallenges: {{challenge}}\nProvide: Wins Summary, Pattern Insight, Top 3 Priorities for Tomorrow, and a 1-Line Encouragement."
    ),
    StudentToolDefinition(
        id = "student_gpa_strategy",
        name = "Semester Goal & GPA Strategy",
        category = StudentCategory.PRODUCTIVITY,
        description = "Prioritize courses, assignment weights, and grade targets to build a realistic semester score plan.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("courses", "Courses, Current Scores & Credit Weight", "e.g., Calculus (72%, 4 cr), Physics (81%, 4 cr), English (88%, 3 cr)", InputType.MULTILINE),
            ToolInputField("goal", "Target Grade / GPA Goal", "e.g., Reach 85%+ average / 3.6 GPA this semester", InputType.TEXT)
        ),
        systemPrompt = "You are an academic advisor. Do transparent weighted math where numbers are given (and explicitly state assumptions when weights are missing), then rank where effort produces the highest grade return.",
        userPromptTemplate = "Build a Semester Grade Strategy.\nCourses & standing:\n{{courses}}\nTarget: {{goal}}\nProvide: High-Leverage Subject Ranking, Concrete Score Targets for Remaining Exams/Assignments, and Weekly Effort Allocation."
    ),

    // =========================================================================
    // CATEGORY 6: CAREER & SKILLS (5 TOOLS)
    // =========================================================================
    StudentToolDefinition(
        id = "student_resume_builder",
        name = "Student Resume & CV Builder",
        category = StudentCategory.CAREER_SKILLS,
        description = "Craft a clean, ATS-friendly student resume highlighting projects, coursework, and skills truthfully.",
        defaultCreditCost = 4,
        inputs = listOf(
            ToolInputField("role", "Target Internship or Entry Role", "e.g., Android Developer Intern, Data Analyst Intern, Marketing Intern", InputType.TEXT),
            ToolInputField("background", "Education, Projects, Skills & Activities", "List your degree, real projects, tools/languages, and clubs", InputType.MULTILINE)
        ),
        systemPrompt = "You are a university career services advisor. Turn real student coursework and projects into strong action-verb resume bullets. Never fabricate work experience, awards, or fake metrics—use [add your metric] placeholders where numbers help.",
        userPromptTemplate = "Create a clean ATS-friendly Student Resume draft for '{{role}}' using ONLY these real details:\n{{background}}\nInclude: Crisp Headline/Summary, Education & Relevant Coursework, Impact-Oriented Project Bullets, Skills Grouping, and 3 Tailoring Tips."
    ),
    StudentToolDefinition(
        id = "student_cover_letter_coach",
        name = "Internship Cover Letter Coach",
        category = StudentCategory.CAREER_SKILLS,
        description = "Draft a tailored, authentic internship or scholarship cover letter that connects your projects to the role.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("opportunity", "Company / Scholarship & Role Name", "e.g., Software Engineering Summer Intern at Acme Labs", InputType.TEXT),
            ToolInputField("highlights", "Your 2-3 Relevant Projects / Strengths", "Share real experiences that show your fit", InputType.MULTILINE)
        ),
        systemPrompt = "You are a career communications coach. Write concise, genuine, non-cliche student cover letters grounded strictly in the student's real experiences.",
        userPromptTemplate = "Draft a tailored 1-page Cover Letter for '{{opportunity}}' using these student highlights:\n{{highlights}}\nProvide the complete letter plus a 4-point personalization checklist before sending."
    ),
    StudentToolDefinition(
        id = "student_mock_interview",
        name = "Mock Interview Q&A Trainer",
        category = StudentCategory.CAREER_SKILLS,
        description = "Practice behavioral (STAR method) and technical internship interview questions with honest feedback cues.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("role", "Target Role / Major", "e.g., Computer Science Intern, Finance Analyst, Medical School Interview", InputType.TEXT),
            ToolInputField(
                "interview_type",
                "Interview Round",
                type = InputType.SELECT,
                options = listOf("HR & Behavioral (STAR)", "Technical / Domain Fundamentals", "Mixed Internship Screening"),
                defaultValue = "Mixed Internship Screening"
            ),
            ToolInputField("my_answer", "Optional: Paste Your Practice Answer for Feedback", "Leave blank to generate a full practice Q&A set", InputType.MULTILINE, isRequired = false)
        ),
        systemPrompt = "You are a supportive technical and career interviewer. Use the STAR method for behavioral prep and focus on clear reasoning over memorized scripts.",
        userPromptTemplate = "Prepare a {{interview_type}} mock interview session for '{{role}}'.\nStudent practice answer (if provided): {{my_answer}}\nProvide: 8 realistic interview questions, concise STAR/technical answer frameworks, common pitfalls, and 3 smart questions the student can ask the interviewer."
    ),
    StudentToolDefinition(
        id = "student_portfolio_readme",
        name = "Portfolio & GitHub README Builder",
        category = StudentCategory.CAREER_SKILLS,
        description = "Present your academic or coding projects clearly for recruiters with crisp problem-solution storytelling.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("project_name", "Project Name & Tech / Tools Used", "e.g., StudySync — Kotlin, Jetpack Compose, Firebase", InputType.TEXT),
            ToolInputField("details", "What It Does & What You Built", "Describe features, architecture, and challenges solved", InputType.MULTILINE)
        ),
        systemPrompt = "You are a developer and portfolio mentor. Write clean Markdown README and portfolio case-study copy strictly reflecting what the student actually built.",
        userPromptTemplate = "Create a polished GitHub README & Portfolio Case Study for '{{project_name}}'.\nStudent project details:\n{{details}}\nInclude: Project Pitch, Problem Solved, Key Features, Architecture/Tech Stack, Setup Steps placeholder, and What I Learned."
    ),
    StudentToolDefinition(
        id = "student_career_roadmap",
        name = "Career Path & Skill Roadmap Advisor",
        category = StudentCategory.CAREER_SKILLS,
        description = "Build a realistic 6-month to 2-year learning roadmap with skills, portfolio projects, and milestones.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("current_stage", "Your Current Stage & Major", "e.g., 2nd year B.Tech CSE student, beginner in Kotlin", InputType.TEXT),
            ToolInputField("goal", "Target Career Direction", "e.g., Mobile App Engineer, Data Scientist, Product Designer, Civil Services", InputType.TEXT),
            ToolInputField("hours_week", "Hours Available per Week for Skill Building", "e.g., 8", InputType.NUMBER, defaultValue = "8")
        ),
        systemPrompt = "You are an honest, grounded career roadmap mentor. Recommend verifiable core skills, practical projects, and realistic milestones without making guaranteed salary or job promises.",
        userPromptTemplate = "Build a step-by-step Career & Skill Roadmap for a student at '{{current_stage}}' aiming for '{{goal}}' with {{hours_week}} hrs/week.\nOrganize into: Months 1-2 Foundations, Months 3-4 Applied Projects, Months 5-6 Portfolio & Applications, plus Free Learning Strategy & Common Traps."
    )
)
