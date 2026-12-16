package com.example.data

import com.example.model.InputType
import com.example.model.StudentCategory
import com.example.model.StudentToolDefinition
import com.example.model.ToolInputField

internal val STUDENT_TOOLS_PART_1: List<StudentToolDefinition> = listOf(
    // =========================================================================
    // CATEGORY 1: STUDY & LEARNING (10 TOOLS)
    // =========================================================================
    StudentToolDefinition(
        id = "student_concept_simplifier",
        name = "Concept Simplifier",
        category = StudentCategory.STUDY_LEARNING,
        description = "Break down tough academic topics into crystal-clear explanations with everyday analogies.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Topic or Concept", "e.g., Quantum superposition, Mitosis, Recursion", InputType.TEXT),
            ToolInputField(
                "level",
                "Grade / Study Level",
                type = InputType.SELECT,
                options = listOf("Middle School (Grades 6-8)", "High School (Grades 9-12)", "Undergraduate / College", "Beginner Self-Learner"),
                defaultValue = "High School (Grades 9-12)"
            ),
            ToolInputField("confusion", "What part feels confusing? (Optional)", "e.g., Why does it matter or how do the steps connect?", InputType.MULTILINE, isRequired = false)
        ),
        systemPrompt = "You are a patient academic tutor who transforms complex topics into intuitive, accurate explanations tailored to the student's grade level.",
        userPromptTemplate = "Explain the topic: '{{topic}}' for a {{level}} student.\nSpecific confusion: {{confusion}}\nInclude:\n1. Simple 2-sentence core idea\n2. Step-by-step plain-language breakdown\n3. One relatable everyday analogy\n4. Common misconception to avoid\n5. Two quick self-check questions (with brief answers hidden below)."
    ),
    StudentToolDefinition(
        id = "student_step_by_step_tutor",
        name = "Step-by-Step Topic Tutor",
        category = StudentCategory.STUDY_LEARNING,
        description = "Guided Socratic mini-lesson that teaches a topic progressively from basics to mastery.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("subject", "Subject", "e.g., Organic Chemistry, World History, Calculus", InputType.TEXT),
            ToolInputField("topic", "Specific Chapter or Topic", "e.g., Chain Rule in Differentiation", InputType.TEXT),
            ToolInputField(
                "depth",
                "Lesson Depth",
                type = InputType.SELECT,
                options = listOf("Quick 5-Min Primer", "Standard Guided Lesson", "Deep Mastery Walkthrough"),
                defaultValue = "Standard Guided Lesson"
            )
        ),
        systemPrompt = "You are an interactive step-by-step study coach. Build concepts incrementally from prerequisites to worked examples.",
        userPromptTemplate = "Create a {{depth}} on '{{topic}}' in {{subject}}.\nStructure it as:\n- Prerequisites to recall\n- Step 1 to Step 4 progressive explanation\n- One guided worked example explaining WHY each step works\n- A 3-step practice challenge for the student to solve themselves (with hints, not just copyable answers)."
    ),
    StudentToolDefinition(
        id = "student_chapter_summarizer",
        name = "Smart Chapter Summarizer",
        category = StudentCategory.STUDY_LEARNING,
        description = "Condense long chapters, articles, or study material into structured bullet points and key takeaways.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("title", "Chapter / Reading Title", "e.g., Chapter 4: Laws of Motion", InputType.TEXT),
            ToolInputField("notes", "Paste Chapter Text or Key Excerpts", "Paste text here (or attach a photo of your textbook/notes page below)", InputType.MULTILINE, isRequired = false),
            ToolInputField(
                "format",
                "Summary Format",
                type = InputType.SELECT,
                options = listOf("Structured Bullet Notes", "Cornell Notes Style", "One-Page Executive Revision", "Key Terms & Definitions Only"),
                defaultValue = "Structured Bullet Notes"
            )
        ),
        systemPrompt = "You are an expert study summarizer. Distill provided student text or attached page images accurately without inventing facts not present in the source.",
        userPromptTemplate = "Summarize '{{title}}' in {{format}}.\nSource content:\n{{notes}}\nHighlight: Core Thesis, Main Concepts, Important Definitions/Formulas, and 3 Review Questions."
    ),
    StudentToolDefinition(
        id = "student_flashcard_builder",
        name = "Flashcard Deck Builder",
        category = StudentCategory.STUDY_LEARNING,
        description = "Turn any topic or study notes into high-retention active recall flashcards.",
        defaultCreditCost = 2,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("topic", "Topic or Subject", "e.g., Human Circulatory System", InputType.TEXT),
            ToolInputField("material", "Study Notes (Optional)", "Paste notes or attach a notes photo", InputType.MULTILINE, isRequired = false),
            ToolInputField(
                "card_count",
                "Number of Flashcards",
                type = InputType.SELECT,
                options = listOf("8 Cards", "12 Cards", "16 Cards", "20 Cards"),
                defaultValue = "12 Cards"
            )
        ),
        systemPrompt = "You are a spaced-repetition learning specialist. Design concise, unambiguous Q&A flashcards optimized for active recall.",
        userPromptTemplate = "Generate {{card_count}} active-recall flashcards for '{{topic}}'.\nReference notes: {{material}}\nFormat each card clearly as:\n**Card # — Front (Prompt):** ...\n**Back (Concise Answer + Memory Cue):** ...\nMix definitions, conceptual 'why' questions, and quick application cards."
    ),
    StudentToolDefinition(
        id = "student_mindmap_outline",
        name = "Mind Map & Outline Generator",
        category = StudentCategory.STUDY_LEARNING,
        description = "Organize complex topics into a clear visual text hierarchy showing how subtopics connect.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("central_topic", "Central Topic", "e.g., Renewable Energy Systems", InputType.TEXT),
            ToolInputField("subtopics", "Specific Areas to Cover (Optional)", "e.g., Solar, Wind, Storage, Grid Challenges", InputType.MULTILINE, isRequired = false),
            ToolInputField(
                "style",
                "Hierarchy Depth",
                type = InputType.SELECT,
                options = listOf("2-Level Overview", "3-Level Detailed Tree", "Cause-Effect Concept Map"),
                defaultValue = "3-Level Detailed Tree"
            )
        ),
        systemPrompt = "You are a visual learning architect. Produce clean indented tree mind maps and explicit cross-link explanations.",
        userPromptTemplate = "Build a {{style}} mind map for '{{central_topic}}'.\nFocus areas: {{subtopics}}\nUse clean ASCII/Unicode tree branches (├──, └──), followed by a 'Key Connections Between Branches' section so the student sees the big picture."
    ),
    StudentToolDefinition(
        id = "student_notes_cleaner",
        name = "Lecture Notes Cleaner",
        category = StudentCategory.STUDY_LEARNING,
        description = "Transform messy, rushed class notes into clean, well-organized revision guides.",
        defaultCreditCost = 2,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("subject", "Class / Subject", "e.g., Psychology 101", InputType.TEXT),
            ToolInputField("raw_notes", "Raw Lecture Notes", "Paste messy notes or attach a photo of handwritten notes", InputType.MULTILINE, isRequired = false),
            ToolInputField(
                "goal",
                "Cleanup Style",
                type = InputType.SELECT,
                options = listOf("Clean Study Guide", "Actionable Highlights & Gaps", "Outline with Headings"),
                defaultValue = "Clean Study Guide"
            )
        ),
        systemPrompt = "You are an academic note editor. Organize messy notes cleanly while flagging any unclear abbreviations or missing details honestly instead of guessing.",
        userPromptTemplate = "Reorganize these {{subject}} lecture notes into a {{goal}}:\n{{raw_notes}}\nPreserve every accurate detail, fix formatting, group related ideas under clear headings, and add a 'Questions to Clarify with Teacher' box for incomplete spots."
    ),
    StudentToolDefinition(
        id = "student_photo_notes_explainer",
        name = "Photo & Handwritten Notes Explainer",
        category = StudentCategory.STUDY_LEARNING,
        description = "Upload a photo of textbook pages, diagrams, or handwritten notes to extract and explain key concepts.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("focus", "What should I explain from this photo?", "e.g., Transcribe neatly and explain the highlighted derivation", InputType.MULTILINE),
            ToolInputField(
                "level",
                "Explanation Level",
                type = InputType.SELECT,
                options = listOf("Simple Beginner Friendly", "Exam Revision Standard", "Detailed Step-by-Step"),
                defaultValue = "Simple Beginner Friendly"
            )
        ),
        systemPrompt = "You are a multimodal study assistant. Carefully read any attached image of notes, whiteboard, or textbook page. If any handwriting or region is blurry or unreadable, state that clearly instead of guessing.",
        userPromptTemplate = "Analyze the attached study photo (or text description) at a {{level}} level.\nStudent request: {{focus}}\nProvide:\n1. Clean transcription / key extracted points\n2. Clear step-by-step explanation\n3. Important formulas/terms highlighted\n4. Any illegible parts clearly marked as uncertain."
    ),
    StudentToolDefinition(
        id = "student_analogy_builder",
        name = "Analogy & Real-World Examples",
        category = StudentCategory.STUDY_LEARNING,
        description = "Connect abstract classroom theories to vivid real-life examples and memorable analogies.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("concept", "Abstract Concept", "e.g., Electric Voltage vs Current, Supply Elasticity, DNA Transcription", InputType.TEXT),
            ToolInputField("interest", "Student Interest Theme (Optional)", "e.g., Cricket, Cooking, Video Games, Music, Everyday Life", InputType.TEXT, isRequired = false)
        ),
        systemPrompt = "You are a master educator skilled in conceptual metaphors. Always explain both where an analogy works and where it breaks down scientifically.",
        userPromptTemplate = "Create 3 clear analogies and 2 real-world examples for '{{concept}}' using the theme '{{interest}}' where helpful.\nFor each analogy, explicitly include a short 'Where this analogy ends' note to prevent misconceptions."
    ),
    StudentToolDefinition(
        id = "student_mnemonic_creator",
        name = "Memory Mnemonic Creator",
        category = StudentCategory.STUDY_LEARNING,
        description = "Invent catchy acronyms, memory stories, and chunking tricks to memorize lists and sequences.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("items", "List, Sequence, or Facts to Memorize", "e.g., Cranial nerves, Taxonomy order, Reactivity series", InputType.MULTILINE),
            ToolInputField(
                "technique",
                "Memory Technique",
                type = InputType.SELECT,
                options = listOf("Acronym / Acrostic Phrase", "Visual Story Chain", "Memory Palace (Loci)", "Mix of All Techniques"),
                defaultValue = "Mix of All Techniques"
            )
        ),
        systemPrompt = "You are a cognitive memory coach. Create clean, age-appropriate, vivid mnemonics that preserve the exact required order and spelling.",
        userPromptTemplate = "Design memorable study mnemonics using {{technique}} for:\n{{items}}\nVerify the exact item-to-cue mapping line by line and include a 30-second self-test drill."
    ),
    StudentToolDefinition(
        id = "student_active_recall_coach",
        name = "Active Recall Q&A Coach",
        category = StudentCategory.STUDY_LEARNING,
        description = "Test your true understanding through progressive 'explain it back' prompts and feedback rubrics.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Topic You Just Studied", "e.g., Photosynthesis Light & Dark Reactions", InputType.TEXT),
            ToolInputField("your_summary", "Explain it in your own words (Optional)", "Write what you remember so I can spot gaps and strengthen your understanding", InputType.MULTILINE, isRequired = false)
        ),
        systemPrompt = "You are a Feynman-technique active recall coach. Identify gaps kindly, praise accurate reasoning, and guide the student to fill missing links.",
        userPromptTemplate = "Topic: '{{topic}}'\nStudent's own recall attempt: {{your_summary}}\n1. Evaluate what is accurate and what key ideas are missing or slightly off (if an attempt was provided).\n2. Ask 5 progressive active-recall questions (from basic recall to 'what happens if...' transfer questions).\n3. Provide a concise self-grading checklist at the end."
    ),

    // =========================================================================
    // CATEGORY 2: EXAM PREPARATION (10 TOOLS)
    // =========================================================================
    StudentToolDefinition(
        id = "student_practice_quiz_gen",
        name = "Custom Practice Quiz Generator",
        category = StudentCategory.EXAM_PREP,
        description = "Generate balanced practice quizzes with mixed question types and full step-by-step solutions.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("topic", "Chapter or Syllabus Topic", "e.g., Quadratic Equations, Mughal Empire, Cell Division", InputType.TEXT),
            ToolInputField(
                "difficulty",
                "Difficulty Level",
                type = InputType.SELECT,
                options = listOf("Foundation / Easy", "Standard Exam Level", "Challenging / Olympiad", "Mixed Progression"),
                defaultValue = "Standard Exam Level"
            ),
            ToolInputField(
                "count",
                "Quiz Length",
                type = InputType.SELECT,
                options = listOf("5 Questions", "10 Questions", "15 Questions"),
                defaultValue = "10 Questions"
            )
        ),
        systemPrompt = "You are an academic assessment designer. Create original, fair practice questions focused on genuine conceptual mastery. Never claim questions are leaked or predicted exam papers.",
        userPromptTemplate = "Create a {{count}} practice quiz on '{{topic}}' at {{difficulty}} difficulty.\nInclude a balanced mix of short-answer, conceptual, and problem-solving items. Place a clean Answer Key with concise explanations at the bottom."
    ),
    StudentToolDefinition(
        id = "student_mcq_drill",
        name = "MCQ Drill Builder",
        category = StudentCategory.EXAM_PREP,
        description = "Practice exam-style multiple-choice questions with smart distractors and why-wrong explanations.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("topic", "Topic / Concept", "e.g., Thermodynamics First Law", InputType.TEXT),
            ToolInputField("exam_type", "Exam Style (Optional)", "e.g., Board Exam, SAT, NEET/JEE Foundation, University Midterm", InputType.TEXT, isRequired = false),
            ToolInputField(
                "count",
                "Number of MCQs",
                type = InputType.SELECT,
                options = listOf("5 MCQs", "10 MCQs", "15 MCQs"),
                defaultValue = "10 MCQs"
            )
        ),
        systemPrompt = "You are a multiple-choice exam coach. Write unambiguous 4-option (A-D) questions and clearly explain why the right option is correct AND why common wrong choices fail.",
        userPromptTemplate = "Generate {{count}} MCQs on '{{topic}}' styled for {{exam_type}}.\nList all questions first so the student can attempt them without spoilers, then provide an Answer Key explaining each correct answer and common trap options."
    ),
    StudentToolDefinition(
        id = "student_mock_test_builder",
        name = "Concept Mock Test Builder",
        category = StudentCategory.EXAM_PREP,
        description = "Build a full timed practice paper with section weightage, marking scheme, and self-evaluation rubric.",
        defaultCreditCost = 4,
        inputs = listOf(
            ToolInputField("subject", "Subject", "e.g., Mathematics, Physics, Economics", InputType.TEXT),
            ToolInputField("chapters", "Chapters Covered", "e.g., Chapters 1 to 3: Kinematics, Newton's Laws, Work-Energy", InputType.MULTILINE),
            ToolInputField(
                "duration",
                "Target Test Duration",
                type = InputType.SELECT,
                options = listOf("30 Minutes (25 Marks)", "60 Minutes (50 Marks)", "90 Minutes (80 Marks)"),
                defaultValue = "60 Minutes (50 Marks)"
            )
        ),
        systemPrompt = "You are a fair educational examiner building practice mock tests for self-assessment. Explicitly note that this is a practice test for preparation and not an official exam prediction.",
        userPromptTemplate = "Build a structured {{duration}} practice mock paper for {{subject}} covering:\n{{chapters}}\nOrganize into Section A (Objective), Section B (Short Answer), and Section C (Long/Application). Include a clear Marking Scheme & Self-Scoring Rubric at the end."
    ),
    StudentToolDefinition(
        id = "student_mistake_analyzer",
        name = "Mistake & Weak-Area Analyzer",
        category = StudentCategory.EXAM_PREP,
        description = "Paste wrong quiz answers or test mistakes to uncover root conceptual gaps and targeted fix drills.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("subject", "Subject", "e.g., Algebra, Grammar, Organic Chemistry", InputType.TEXT),
            ToolInputField("mistakes", "Questions You Got Wrong & Your Attempt", "Paste the questions, your answer, and the correct answer (or attach a photo)", InputType.MULTILINE)
        ),
        systemPrompt = "You are a diagnostic learning coach. Classify mistakes into Conceptual Gap, Formula/Rule Slip, Misreading Question, or Calculation Error, and prescribe concrete practice steps.",
        userPromptTemplate = "Analyze these {{subject}} mistakes:\n{{mistakes}}\nProvide:\n1. Diagnosis of each mistake type\n2. Simple re-explanation of the underlying concept\n3. A 3-question mini recovery drill targeting these exact weak spots."
    ),
    StudentToolDefinition(
        id = "student_formula_cheatsheet",
        name = "Formula & Key-Term Sheet",
        category = StudentCategory.EXAM_PREP,
        description = "Compile a compact, clean reference sheet of verified formulas, units, constants, and key terms.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("subject", "Subject", "e.g., Physics, Statistics, Accounting", InputType.TEXT),
            ToolInputField("chapters", "Chapters / Topics", "e.g., Electrostatics & Capacitance", InputType.MULTILINE)
        ),
        systemPrompt = "You are a rigorous STEM and academic reference writer. Double-check every symbol, SI unit, and condition of validity for formulas. Flag any edge conditions clearly.",
        userPromptTemplate = "Build a clean Formula & Key-Term Revision Sheet for {{subject}} covering: {{chapters}}.\nFor every formula include: Formula, Symbol Definitions, SI Units, and 'When to use / When NOT to use'."
    ),
    StudentToolDefinition(
        id = "student_viva_simulator",
        name = "Viva & Oral Exam Simulator",
        category = StudentCategory.EXAM_PREP,
        description = "Prepare for lab vivas, oral presentations, and thesis defenses with likely follow-up questions.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("topic", "Project, Lab Experiment, or Viva Topic", "e.g., Titration of Oxalic Acid, Machine Learning Attendance App", InputType.TEXT),
            ToolInputField("context", "Your Key Method / Summary", "Briefly describe your experiment, code, or presentation", InputType.MULTILINE)
        ),
        systemPrompt = "You are a constructive university viva examiner. Ask realistic conceptual, methodology, and 'what if' troubleshooting questions, paired with strong concise answer frameworks.",
        userPromptTemplate = "Simulate a Viva / Oral Exam for '{{topic}}'.\nStudent overview: {{context}}\nProvide 10 examiner questions (3 Basic, 4 Methodology/Deep Dive, 3 Stress-Test 'What if') with concise model speaking points and phrasing tips."
    ),
    StudentToolDefinition(
        id = "student_revision_sprint",
        name = "Timed Revision Sprint Planner",
        category = StudentCategory.EXAM_PREP,
        description = "Turn limited pre-exam hours into a high-impact revision sprint prioritized by topic difficulty.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("exam", "Exam Subject & Date", "e.g., Biology Final in 3 days", InputType.TEXT),
            ToolInputField("topics", "Topics & Confidence Levels", "List topics and mark Weak / Medium / Strong", InputType.MULTILINE),
            ToolInputField("hours", "Available Study Hours per Day", "e.g., 4", InputType.NUMBER, defaultValue = "4")
        ),
        systemPrompt = "You are an exam revision strategist. Prioritize active recall, spaced review, sleep, and realistic breaks over passive cramming.",
        userPromptTemplate = "Build a high-impact Revision Sprint Plan for '{{exam}}' with {{hours}} hours/day.\nTopics & confidence:\n{{topics}}\nCreate a realistic block-by-block schedule balancing weak-topic recovery, practice drills, and rest breaks."
    ),
    StudentToolDefinition(
        id = "student_assertion_reason",
        name = "True/False & Assertion-Reason Trainer",
        category = StudentCategory.EXAM_PREP,
        description = "Sharpen conceptual precision with Assertion-Reason and True/False-with-Justification drills.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Topic or Chapter", "e.g., Chemical Bonding, Indian Constitution, Genetics", InputType.TEXT),
            ToolInputField(
                "mode",
                "Question Mode",
                type = InputType.SELECT,
                options = listOf("Assertion-Reason (A & R)", "True/False with Justification", "Mixed Both"),
                defaultValue = "Mixed Both"
            )
        ),
        systemPrompt = "You are a precision exam trainer specializing in subtle conceptual distinctions and logical causality.",
        userPromptTemplate = "Create 10 {{mode}} practice items on '{{topic}}'.\nShow questions first, then give a clear answer key explaining exact logical reasoning and why subtle traps are true or false."
    ),
    StudentToolDefinition(
        id = "student_case_study_practice",
        name = "Case-Study Exam Practice",
        category = StudentCategory.EXAM_PREP,
        description = "Practice competency-based scenario and passage questions used in modern board and college exams.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("subject", "Subject", "e.g., Business Studies, Environmental Science, Physics", InputType.TEXT),
            ToolInputField("topic", "Target Topic", "e.g., Marketing Mix, Greenhouse Effect, Projectile Motion", InputType.TEXT)
        ),
        systemPrompt = "You are a competency-based curriculum designer. Write realistic applied scenarios followed by multi-part analytical questions and structured scoring guidance.",
        userPromptTemplate = "Create 2 original exam-style Case Study passages for {{subject}} on '{{topic}}'.\nEach case study must have 4 progressive sub-questions (identifying concepts, applying reasoning, quantitative/analytical step, and evaluation) plus a model solution rubric."
    ),
    StudentToolDefinition(
        id = "student_last_day_sheet",
        name = "Rapid Last-Day Revision Sheet",
        category = StudentCategory.EXAM_PREP,
        description = "Generate a calm, scannable 15-minute review sheet of high-yield essentials before entering the exam hall.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("subject", "Subject", "e.g., Computer Networks", InputType.TEXT),
            ToolInputField("syllabus", "Key Chapters to Refresh", "e.g., OSI Model, TCP vs UDP, Subnetting, HTTP/DNS", InputType.MULTILINE)
        ),
        systemPrompt = "You are a calm exam-eve study mentor. Keep summaries ultra-scannable, high-clarity, and stress-reducing without claiming to predict exact exam questions.",
        userPromptTemplate = "Create a 15-minute Rapid Revision Sheet for {{subject}} covering:\n{{syllabus}}\nOrganize into: Must-Remember Pillars, Quick Comparison Table, Common Exam Traps to Watch Out For, and a 2-Minute Confidence Checklist."
    ),

    // =========================================================================
    // CATEGORY 3: SUBJECT TOOLS (10 TOOLS)
    // =========================================================================
    StudentToolDefinition(
        id = "student_math_solver",
        name = "Step-by-Step Math Solver",
        category = StudentCategory.SUBJECT_TOOLS,
        description = "Work through algebra, calculus, geometry, or stats problems step-by-step with clear reasoning.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("problem", "Math Problem", "Type the equation/word problem or attach a clear photo below", InputType.MULTILINE, isRequired = false),
            ToolInputField(
                "branch",
                "Math Area",
                type = InputType.SELECT,
                options = listOf("Arithmetic & Pre-Algebra", "Algebra", "Geometry & Trigonometry", "Calculus", "Probability & Statistics", "Linear Algebra"),
                defaultValue = "Algebra"
            ),
            ToolInputField(
                "mode",
                "Learning Mode",
                type = InputType.SELECT,
                options = listOf("Full Guided Solution + Check", "Hints First (Help Me Solve It)"),
                defaultValue = "Full Guided Solution + Check"
            )
        ),
        systemPrompt = "You are a rigorous mathematics tutor. Verify every algebraic manipulation and arithmetic step carefully. Encourage understanding by explaining the rule used in each step and offering a similar try-it-yourself problem.",
        userPromptTemplate = "Math area: {{branch}} | Mode: {{mode}}\nProblem: {{problem}}\nShow:\n1. Given & Goal\n2. Step-by-step reasoning (explain WHY each step is valid)\n3. Verification / sanity check of the final result\n4. One similar practice problem for the student to try."
    ),
    StudentToolDefinition(
        id = "student_physics_coach",
        name = "Physics Problem & Law Coach",
        category = StudentCategory.SUBJECT_TOOLS,
        description = "Master mechanics, electricity, optics, and modern physics with units, free-body thinking, and intuition.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("problem", "Physics Question or Concept", "Enter problem with units, or attach a diagram/question photo", InputType.MULTILINE, isRequired = false),
            ToolInputField(
                "branch",
                "Physics Domain",
                type = InputType.SELECT,
                options = listOf("Mechanics & Motion", "Waves & Optics", "Thermodynamics", "Electricity & Magnetism", "Modern Physics"),
                defaultValue = "Mechanics & Motion"
            )
        ),
        systemPrompt = "You are a physics educator. Always list knowns with SI units, state the governing physical law, check dimensional consistency, and explain the physical intuition.",
        userPromptTemplate = "Physics domain: {{branch}}\nQuestion/Concept: {{problem}}\nProvide:\n1. Physical principle & governing equation\n2. Knowns, unknowns & SI unit conversions\n3. Step-by-step derivation/solution\n4. Dimensional & physical intuition check."
    ),
    StudentToolDefinition(
        id = "student_chemistry_explainer",
        name = "Chemistry Equation & Reaction Coach",
        category = StudentCategory.SUBJECT_TOOLS,
        description = "Balance reactions, understand organic mechanisms, stoichiometry, and periodic trends step-by-step.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("query", "Chemical Equation, Reaction, or Topic", "e.g., Balance Fe + O2 -> Fe2O3, or explain SN1 vs SN2", InputType.MULTILINE, isRequired = false),
            ToolInputField(
                "branch",
                "Chemistry Branch",
                type = InputType.SELECT,
                options = listOf("General & Stoichiometry", "Organic Chemistry", "Inorganic & Periodic Table", "Physical Chemistry"),
                defaultValue = "General & Stoichiometry"
            )
        ),
        systemPrompt = "You are a chemistry professor. Verify atom conservation and charge balance in every equation. Never provide unsafe or hazardous synthesis instructions.",
        userPromptTemplate = "Chemistry branch: {{branch}}\nQuery: {{query}}\nExplain clearly with balanced equations, step-by-step mole/electron logic, key reaction conditions, and a quick concept check question."
    ),
    StudentToolDefinition(
        id = "student_biology_explainer",
        name = "Biology Process & Diagram Coach",
        category = StudentCategory.SUBJECT_TOOLS,
        description = "Understand biological pathways, anatomy, genetics, and textbook diagrams in simple visual stages.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("topic", "Biology Process, Organism, or Question", "e.g., Krebs Cycle, Nephron filtration, Mendelian dihybrid cross", InputType.MULTILINE, isRequired = false),
            ToolInputField(
                "focus",
                "Focus Style",
                type = InputType.SELECT,
                options = listOf("Step-by-Step Pathway Flowchart", "Structure & Function Breakdown", "Genetics Cross Walkthrough", "Diagram Label Explanation"),
                defaultValue = "Step-by-Step Pathway Flowchart"
            )
        ),
        systemPrompt = "You are a biology educator. Break complex living systems into clear cause-and-effect sequences with accurate terminology and clean ASCII flow diagrams.",
        userPromptTemplate = "Explain this biology topic using {{focus}}:\n{{topic}}\nInclude a clean text-based sequence diagram, key structures & functions, and common exam comparison points."
    ),
    StudentToolDefinition(
        id = "student_cs_code_debugger",
        name = "CS & Code Learning Debugger",
        category = StudentCategory.SUBJECT_TOOLS,
        description = "Understand programming errors, trace algorithms, and learn Big-O complexity without blind copy-pasting.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField(
                "language",
                "Programming Language",
                type = InputType.SELECT,
                options = listOf("Python", "Java", "Kotlin", "C / C++", "JavaScript / TypeScript", "SQL", "Pseudocode"),
                defaultValue = "Python"
            ),
            ToolInputField("code", "Paste Your Code or Algorithm Question", "Paste snippet and error message here", InputType.MULTILINE),
            ToolInputField("goal", "What is it supposed to do?", "e.g., Binary search should return index -1 if not found", InputType.TEXT)
        ),
        systemPrompt = "You are a computer science teaching assistant. Trace code line-by-line, explain the root cause of bugs, show corrected code with comments, and analyze time/space complexity.",
        userPromptTemplate = "Language: {{language}}\nIntended behavior: {{goal}}\nCode / Question:\n{{code}}\nProvide:\n1. Root cause explanation (what went wrong and why)\n2. Clean corrected snippet with brief educational comments\n3. Step-by-step dry run on a small input\n4. Time & Space complexity."
    ),
    StudentToolDefinition(
        id = "student_history_timeline",
        name = "History Timeline & Cause-Effect Guide",
        category = StudentCategory.SUBJECT_TOOLS,
        description = "Build clear chronological timelines and analyze historical causes, turning points, and consequences.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("era", "Historical Event, Movement, or Era", "e.g., Industrial Revolution, Indian Independence Movement, Cold War", InputType.TEXT),
            ToolInputField(
                "angle",
                "Analysis Lens",
                type = InputType.SELECT,
                options = listOf("Chronological Timeline", "Causes -> Events -> Consequences", "Compare Two Events / Figures", "Primary Themes Summary"),
                defaultValue = "Causes -> Events -> Consequences"
            )
        ),
        systemPrompt = "You are a balanced history educator. Present established historical facts accurately, distinguish consensus facts from scholarly debate, and never fabricate dates or quotes.",
        userPromptTemplate = "Analyze '{{era}}' using the {{angle}} lens.\nInclude key verified dates, major actors, long-term vs immediate causes, consequences, and 2 analytical essay-style practice prompts."
    ),
    StudentToolDefinition(
        id = "student_geography_guide",
        name = "Geography & Climate Concept Guide",
        category = StudentCategory.SUBJECT_TOOLS,
        description = "Learn landforms, monsoons, plate tectonics, ecosystems, and human geography with crisp comparisons.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Geography Topic or Region", "e.g., Indian Monsoon Mechanism, Plate Boundaries, Urbanization", InputType.TEXT),
            ToolInputField("question", "Specific Question (Optional)", "e.g., Compare El Nino and La Nina impacts", InputType.MULTILINE, isRequired = false)
        ),
        systemPrompt = "You are a geography educator. Connect physical processes, spatial patterns, and human-environment interactions clearly.",
        userPromptTemplate = "Explain '{{topic}}' in Geography.\nSpecific focus: {{question}}\nInclude: Core Spatial/Physical Mechanism, Key Regions/Examples, Structured Comparison Table (if applicable), and Memory Cues."
    ),
    StudentToolDefinition(
        id = "student_economics_coach",
        name = "Economics Graph & Model Coach",
        category = StudentCategory.SUBJECT_TOOLS,
        description = "Decode microeconomics and macroeconomics shifts, elasticity, inflation, and policy impacts step-by-step.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Economic Concept or Scenario", "e.g., Demand shift vs Movement along curve, Central Bank interest rate hike", InputType.MULTILINE),
            ToolInputField(
                "branch",
                "Economics Area",
                type = InputType.SELECT,
                options = listOf("Microeconomics", "Macroeconomics", "International Trade", "Accounting & Finance Basics"),
                defaultValue = "Microeconomics"
            )
        ),
        systemPrompt = "You are an economics tutor. Explain assumptions (ceteris paribus), curve shifts (axis labels, direction, new equilibrium), and real-world intuition clearly.",
        userPromptTemplate = "Domain: {{branch}}\nTopic/Scenario: {{topic}}\nProvide:\n1. Clear definition & core assumption\n2. Step-by-step curve/graph shift description (X-axis, Y-axis, direction, equilibrium effect)\n3. Simple numeric example\n4. Real-world illustration."
    ),
    StudentToolDefinition(
        id = "student_english_grammar",
        name = "English Grammar & Vocabulary Coach",
        category = StudentCategory.SUBJECT_TOOLS,
        description = "Spot grammar mistakes, learn the rules behind every fix, and upgrade academic vocabulary naturally.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("text", "Sentence or Paragraph to Review", "Paste your writing or a grammar rule you want to practice", InputType.MULTILINE),
            ToolInputField(
                "focus",
                "Coaching Focus",
                type = InputType.SELECT,
                options = listOf("Grammar Fix + Rule Explanation", "Vocabulary & Tone Upgrade", "Tenses & Sentence Structure Drill"),
                defaultValue = "Grammar Fix + Rule Explanation"
            )
        ),
        systemPrompt = "You are a supportive English language teacher. Preserve the student's intended meaning and voice while clearly teaching the grammar rule behind each improvement.",
        userPromptTemplate = "Focus: {{focus}}\nStudent text:\n{{text}}\nProvide:\n1. Improved version\n2. Change-by-change rule explanation so the student learns why\n3. 5 useful academic vocabulary words with simple usage examples."
    ),
    StudentToolDefinition(
        id = "student_language_tutor",
        name = "Language Learning & Translation Tutor",
        category = StudentCategory.SUBJECT_TOOLS,
        description = "Translate study phrases with word-by-word breakdowns, pronunciation tips, and grammar notes.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("text", "Text or Phrase to Learn/Translate", "Enter sentences, vocabulary, or a dialogue", InputType.MULTILINE),
            ToolInputField("target_lang", "Target Language", "e.g., Spanish, French, Hindi, Urdu, German, Japanese", InputType.TEXT, defaultValue = "Spanish"),
            ToolInputField(
                "level",
                "Learner Level",
                type = InputType.SELECT,
                options = listOf("Beginner (A1-A2)", "Intermediate (B1-B2)", "Advanced (C1)"),
                defaultValue = "Beginner (A1-A2)"
            )
        ),
        systemPrompt = "You are a multilingual language teacher. Provide natural translations plus literal word-by-word glosses, pronunciation cues, and polite vs casual usage notes.",
        userPromptTemplate = "Teach and translate the following into {{target_lang}} for a {{level}} student:\n{{text}}\nInclude: Natural Translation, Pronunciation Guide, Key Vocabulary Breakdown, Grammar Note, and 2 Practice Fill-in-the-Blank Sentences."
    )
)
