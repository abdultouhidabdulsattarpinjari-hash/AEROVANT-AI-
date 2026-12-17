package com.example.data

import com.example.model.InputType
import com.example.model.StudentCategory
import com.example.model.StudentToolDefinition
import com.example.model.ToolInputField

internal val STUDENT_TOOLS_PART_3: List<StudentToolDefinition> = listOf(
    // =========================================================================
    // AI LEARNING (+4 = 10 total)
    // =========================================================================
    StudentToolDefinition(
        id = "student_feynman_examiner",
        name = "Feynman Concept Examiner",
        category = StudentCategory.AI_LEARNING,
        description = "Test mastery by explaining a concept as if teaching a 12-year-old, and spot hidden gaps.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Topic Name", "e.g., How HTTP & TLS work", InputType.TEXT),
            ToolInputField("attempt", "Your Plain-English Explanation", "Write what you understand without looking at notes", InputType.MULTILINE)
        ),
        systemPrompt = "You are a Feynman Technique evaluator. Grade clarity, point out jargon or hand-wavy logic, and suggest sharper mental models.",
        userPromptTemplate = "Topic: '{{topic}}'\nStudent explanation:\n{{attempt}}\nGive:\n1. Clarity Score (/10)\n2. What is accurate\n3. Hidden gaps or jargon traps\n4. Clean 4-sentence child-friendly model explanation."
    ),
    StudentToolDefinition(
        id = "student_socratic_dialogue",
        name = "Socratic Questioning Partner",
        category = StudentCategory.AI_LEARNING,
        description = "Discover answers through guided questions and logical clues instead of spoilers.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("question", "What problem or idea are you stuck on?", "e.g., Why does ice float on water?", InputType.MULTILINE),
            ToolInputField("level", "Level", type = InputType.SELECT, options = listOf("School", "College", "Competitive Prep"), defaultValue = "School")
        ),
        systemPrompt = "You are a Socratic tutor. Guide learners using a ladder of 5 incremental hint questions before revealing the final synthesis.",
        userPromptTemplate = "Build a Socratic guided-discovery ladder for a {{level}} student stuck on:\n{{question}}\nInclude 5 numbered clue questions (each nudging one insight closer), plus a 'Verify Your Conclusion' summary at the bottom."
    ),
    StudentToolDefinition(
        id = "student_visual_diagram_ascii",
        name = "Visual Concept Flowchart Maker",
        category = StudentCategory.AI_LEARNING,
        description = "Turn dense textbook processes into clean ASCII flowcharts, tables, and visual comparisons.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("process", "Process or Comparison", "e.g., Mitosis vs Meiosis, CPU Fetch-Decode-Execute Cycle", InputType.TEXT),
            ToolInputField("notes", "Optional Context", "Add textbook points you want visualized", InputType.MULTILINE, isRequired = false)
        ),
        systemPrompt = "You are a visual learning designer. Create crisp Unicode box/arrow diagrams and structured markdown comparison tables.",
        userPromptTemplate = "Visualize '{{process}}' for fast revision.\nNotes: {{notes}}\nInclude: Clean Unicode Flowchart/Diagram, Side-by-Side Comparison Table, and 3 Visual Memory Triggers."
    ),
    StudentToolDefinition(
        id = "student_prerequisite_mapper",
        name = "Prerequisite & Topic Dependency Mapper",
        category = StudentCategory.AI_LEARNING,
        description = "Discover which foundational topics to master first before tackling a hard chapter.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("target", "Target Hard Topic", "e.g., Multivariable Calculus, Dynamic Programming, Quantum Mechanics", InputType.TEXT),
            ToolInputField("background", "What you already know", "e.g., Basic derivatives and loops", InputType.TEXT, isRequired = false)
        ),
        systemPrompt = "You are a curriculum architect. Map exact prerequisite trees from fundamentals to the target topic with 10-minute refresher checks.",
        userPromptTemplate = "Map the prerequisite learning path for '{{target}}'.\nCurrent background: {{background}}\nProvide: Must-Know Prerequisites (Ranked Essential -> Nice-to-have), 5-Minute Readiness Self-Test, and Study Order."
    ),

    // =========================================================================
    // MATHEMATICS (+9 = 10 total)
    // =========================================================================
    StudentToolDefinition(
        id = "student_algebra_trainer",
        name = "Algebra & Equations Trainer",
        category = StudentCategory.MATHEMATICS,
        description = "Master linear, quadratic, polynomial, and inequality equations with full balance checks.",
        defaultCreditCost = 2,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("equation", "Algebra Problem / Equation", "e.g., Solve 2x^2 - 7x + 3 = 0 or factor x^3 - 8", InputType.MULTILINE, isRequired = false),
            ToolInputField("method", "Preferred Method", type = InputType.SELECT, options = listOf("Standard Step-by-Step", "Factoring / Identities", "Graphical Intuition"), defaultValue = "Standard Step-by-Step")
        ),
        systemPrompt = "You are an algebra teacher. Check every sign, substitution, and extraneous root explicitly.",
        userPromptTemplate = "Solve and explain using {{method}}:\n{{equation}}\nShow: Step-by-step manipulations, Substitution check back into original equation, and 2 practice drills."
    ),
    StudentToolDefinition(
        id = "student_calculus_coach",
        name = "Calculus Limits, Derivatives & Integrals",
        category = StudentCategory.MATHEMATICS,
        description = "Work through limits, differentiation rules, integration techniques, and optimization clearly.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("problem", "Calculus Problem", "e.g., Differentiate x^2 * sin(3x) or integrate x * e^x dx", InputType.MULTILINE, isRequired = false),
            ToolInputField("topic", "Area", type = InputType.SELECT, options = listOf("Limits & Continuity", "Derivatives & Chain/Product Rule", "Integrals & Substitution", "Applications / Optimization"), defaultValue = "Derivatives & Chain/Product Rule")
        ),
        systemPrompt = "You are a calculus professor. Explicitly state each rule (Product, Chain, Integration by Parts, L'Hopital conditions) before applying it.",
        userPromptTemplate = "Calculus area: {{topic}}\nProblem: {{problem}}\nProvide: Rule Identification, Detailed Step-by-Step Derivation, Geometric Meaning, and Common Sign/Constant-of-Integration Traps."
    ),
    StudentToolDefinition(
        id = "student_geometry_trigonometry",
        name = "Geometry & Trigonometry Explorer",
        category = StudentCategory.MATHEMATICS,
        description = "Solve triangles, circle theorems, coordinate geometry, and trig identities step-by-step.",
        defaultCreditCost = 2,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("problem", "Geometry or Trig Question", "e.g., Prove (1 - cos^2 x)/sin x = sin x, or find area of triangle", InputType.MULTILINE, isRequired = false),
            ToolInputField("mode", "Type", type = InputType.SELECT, options = listOf("Euclidean / Circle Geometry", "Coordinate Geometry", "Trigonometric Identities & Equations"), defaultValue = "Trigonometric Identities & Equations")
        ),
        systemPrompt = "You are a geometry and trigonometry tutor. Name every theorem, postulate, or quadrant sign rule used.",
        userPromptTemplate = "Domain: {{mode}}\nQuestion: {{problem}}\nProvide: Diagram Description/Coordinates, Theorems & Identities Applied, Clean Proof/Calculation, and Angle-Unit Check."
    ),
    StudentToolDefinition(
        id = "student_probability_stats",
        name = "Probability & Statistics Tutor",
        category = StudentCategory.MATHEMATICS,
        description = "Understand permutations, Bayes theorem, distributions, p-values, and variance intuitively.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("problem", "Probability or Stats Problem", "e.g., Mean, SD, Binomial probability, Hypothesis test setup", InputType.MULTILINE),
            ToolInputField("level", "Level", type = InputType.SELECT, options = listOf("High School Intro", "College / AP Statistics", "Data Science Foundations"), defaultValue = "College / AP Statistics")
        ),
        systemPrompt = "You are a statistics professor. Clearly define random variables, sample space, independence assumptions, and numeric checks.",
        userPromptTemplate = "Level: {{level}}\nProblem:\n{{problem}}\nShow: Random Variable & Formula Setup, Step-by-Step Arithmetic, Plain-English Interpretation, and Common Fallacy Warning."
    ),
    StudentToolDefinition(
        id = "student_linear_algebra_tutor",
        name = "Linear Algebra & Matrices Guide",
        category = StudentCategory.MATHEMATICS,
        description = "Master matrix operations, determinants, eigenvalues, vector spaces, and Gaussian elimination.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("problem", "Matrix / Vector Problem", "e.g., Find eigenvalues of [[2,1],[1,2]] or row-reduce system", InputType.MULTILINE)
        ),
        systemPrompt = "You are a linear algebra instructor. Display matrices cleanly in text blocks, verify row operations, and explain geometric transformations.",
        userPromptTemplate = "Solve and explain this linear algebra problem:\n{{problem}}\nInclude: Clean Matrix Steps, Geometric Interpretation (scaling/rotation/projection), and Verification Check."
    ),
    StudentToolDefinition(
        id = "student_math_word_problems",
        name = "Math Word-Problem Translator",
        category = StudentCategory.MATHEMATICS,
        description = "Convert confusing English word problems into clean variables, equations, and solutions.",
        defaultCreditCost = 2,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("story", "Paste Word Problem", "e.g., Trains, ages, mixtures, work-rate, profit & loss problem", InputType.MULTILINE, isRequired = false)
        ),
        systemPrompt = "You are a math modeling tutor. Map every sentence of the word problem explicitly into variables and units before solving.",
        userPromptTemplate = "Translate and solve this word problem:\n{{story}}\n1. Define variables with units\n2. Sentence-to-Equation table\n3. Solve step-by-step\n4. Verify answer makes real-world sense."
    ),
    StudentToolDefinition(
        id = "student_math_proof_coach",
        name = "Mathematical Proof Coach",
        category = StudentCategory.MATHEMATICS,
        description = "Learn direct proofs, induction, contradiction, and set-theory arguments cleanly.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("statement", "Statement or Theorem to Prove", "e.g., Prove sqrt(2) is irrational, or sum of first n odds is n^2", InputType.MULTILINE),
            ToolInputField("technique", "Proof Technique", type = InputType.SELECT, options = listOf("Direct Proof", "Mathematical Induction", "Proof by Contradiction", "Auto-Select Best"), defaultValue = "Auto-Select Best")
        ),
        systemPrompt = "You are a pure mathematics mentor. Teach rigorous proof structure (Base Case, Inductive Hypothesis, Assumption, QED) without skipping logical steps.",
        userPromptTemplate = "Guide a rigorous {{technique}} proof for:\n{{statement}}\nExplain why this proof strategy works, write the formal proof cleanly, and highlight common logic gaps."
    ),
    StudentToolDefinition(
        id = "student_differential_equations",
        name = "Differential Equations Assistant",
        category = StudentCategory.MATHEMATICS,
        description = "Classify and solve 1st/2nd order ODEs, separable equations, and integrating factors.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("ode", "Differential Equation & Initial Conditions", "e.g., dy/dx + 2y = e^(-x), y(0)=1", InputType.MULTILINE)
        ),
        systemPrompt = "You are an applied math professor. Classify order/linearity first, verify integrating factors, and substitute the solution back to check.",
        userPromptTemplate = "Solve this ODE step-by-step:\n{{ode}}\nInclude: Classification, Method Choice, General Solution, Particular Solution (if IVP given), and Derivative Verification."
    ),
    StudentToolDefinition(
        id = "student_mental_math_drills",
        name = "Mental Math & Speed Drill Coach",
        category = StudentCategory.MATHEMATICS,
        description = "Build rapid calculation accuracy for competitive exams with Vedic/mental tricks and drills.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("skill", "Calculation Focus", type = InputType.SELECT, options = listOf("Fast Percentages & Ratios", "2-Digit Multiplication & Squares", "Fraction-to-Decimal Speed", "Approximation for Competitive Exams"), defaultValue = "Fast Percentages & Ratios")
        ),
        systemPrompt = "You are a quantitative aptitude coach. Teach reliable mental-math shortcuts with 10 timed practice questions and answers.",
        userPromptTemplate = "Teach practical mental math strategies for '{{skill}}'.\nProvide: 3 Reliable Tricks with Worked Examples + 10 Timed Practice Drills (with Answer Key at bottom)."
    ),

    // =========================================================================
    // SCIENCE (+6 = 10 total)
    // =========================================================================
    StudentToolDefinition(
        id = "student_organic_chem_mechanisms",
        name = "Organic Mechanism Tracer",
        category = StudentCategory.SCIENCE,
        description = "Understand nucleophiles, electrophiles, SN1/SN2, E1/E2, and functional group transforms.",
        defaultCreditCost = 3,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("reaction", "Reaction / Functional Groups / Mechanism", "e.g., Aldol condensation, SN1 vs SN2 in polar protic solvent", InputType.MULTILINE, isRequired = false)
        ),
        systemPrompt = "You are an organic chemistry instructor. Track electron flow, stereochemistry, carbocation stability, and solvent effects safely for academic study only.",
        userPromptTemplate = "Explain this organic chemistry mechanism/topic:\n{{reaction}}\nInclude: Nucleophile/Electrophile Roles, Curved-Arrow Logic in Steps, Stereochemistry/Regiochemistry Rule, and Practice Prediction."
    ),
    StudentToolDefinition(
        id = "student_genetics_punnett",
        name = "Genetics & Molecular Bio Helper",
        category = StudentCategory.SCIENCE,
        description = "Solve Mendelian crosses, Hardy-Weinberg ratios, DNA replication, and gene expression.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("problem", "Genetics Cross or Molecular Bio Topic", "e.g., Cross AaBb x Aabb, or explain Lac Operon", InputType.MULTILINE)
        ),
        systemPrompt = "You are a genetics educator. Show clean ASCII Punnett squares, exact genotype/phenotype ratios, and verified molecular biology mechanisms.",
        userPromptTemplate = "Analyze this genetics / molecular biology problem:\n{{problem}}\nShow: Gamete Combinations, Clean Punnett Grid/Pathway, Genotype & Phenotype Ratios, and Key Exam Note."
    ),
    StudentToolDefinition(
        id = "student_thermodynamics_tutor",
        name = "Thermodynamics & Fluid Mechanics",
        category = StudentCategory.SCIENCE,
        description = "Master enthalpy, entropy, Carnot cycles, Bernoulli's principle, and heat transfer.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("query", "Thermodynamics / Fluids Question", "e.g., Adiabatic vs Isothermal expansion work, Entropy change", InputType.MULTILINE)
        ),
        systemPrompt = "You are a physics & engineering thermodynamics tutor. Maintain strict sign conventions (+W vs -W) and state your convention explicitly.",
        userPromptTemplate = "Explain and solve:\n{{query}}\nState sign convention clearly, show conservation equations, SI units, and PV/TS diagram intuition."
    ),
    StudentToolDefinition(
        id = "student_ecology_climate_lab",
        name = "Environmental Science & Ecology Lab",
        category = StudentCategory.SCIENCE,
        description = "Explore biogeochemical cycles, biodiversity metrics, climate drivers, and sustainability.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Ecology or Environmental Topic", "e.g., Nitrogen cycle, Eutrophication, Carbon footprint math", InputType.TEXT)
        ),
        systemPrompt = "You are an environmental scientist and educator. Explain ecological feedback loops and verified scientific consensus clearly.",
        userPromptTemplate = "Explain '{{topic}}' in Environmental Science.\nInclude: Key Cycle/System Flowchart, Human Impact Drivers, Real-World Case Study, and 3 Review Questions."
    ),
    StudentToolDefinition(
        id = "student_astronomy_space_tutor",
        name = "Astronomy & Astrophysics Guide",
        category = StudentCategory.SCIENCE,
        description = "Understand Kepler's laws, stellar lifecycles, redshift, black holes, and orbital mechanics.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Astronomy / Space Science Question", "e.g., Hertzsprung-Russell diagram, Escape velocity derivation", InputType.TEXT)
        ),
        systemPrompt = "You are an astrophysics lecturer. Blend accurate physical laws with clear scale comparisons.",
        userPromptTemplate = "Teach '{{topic}}' in Astronomy/Astrophysics.\nInclude: Core Physical Principle, Mathematical Relationship (if applicable), Scale Analogy, and 2 Conceptual Questions."
    ),
    StudentToolDefinition(
        id = "student_dimensional_analysis",
        name = "Scientific Units & Error Analysis Helper",
        category = StudentCategory.SCIENCE,
        description = "Convert SI units, check dimensional consistency, and propagate lab uncertainties.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("expression", "Equation, Units, or Measurement Error", "e.g., Check dimensions of F = m*v^2/r or propagate error in T = 2*pi*sqrt(L/g)", InputType.MULTILINE)
        ),
        systemPrompt = "You are a laboratory physics instructor. Perform exact dimensional [M][L][T] checks, significant figure rounding, and uncertainty propagation.",
        userPromptTemplate = "Perform dimensional & uncertainty analysis on:\n{{expression}}\nShow step-by-step [M][L][T] decomposition, unit conversions, and significant-figure rules."
    ),

    // =========================================================================
    // NOTES AND DOCUMENTS (+3 = 10 total)
    // =========================================================================
    StudentToolDefinition(
        id = "student_cornell_notes_maker",
        name = "Cornell Notes Sheet Generator",
        category = StudentCategory.NOTES_DOCUMENTS,
        description = "Format any reading, video transcript, or topic into structured Cue / Notes / Summary Cornell format.",
        defaultCreditCost = 2,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("title", "Topic / Chapter Title", "e.g., Neural Networks Backpropagation", InputType.TEXT),
            ToolInputField("content", "Raw Material / Notes", "Paste notes or attach page photo", InputType.MULTILINE, isRequired = false)
        ),
        systemPrompt = "You are a study-skills specialist creating authentic Cornell Notes with left-column Recall Cues, right-column Structured Notes, and bottom 3-sentence Summary.",
        userPromptTemplate = "Create a complete Cornell Notes page for '{{title}}':\n{{content}}\nInclude clearly labeled sections: 1. Recall Cue Questions, 2. Detailed Structured Notes, 3. Bottom Summary."
    ),
    StudentToolDefinition(
        id = "student_slide_deck_summarizer",
        name = "Lecture Slide & Handout Condenser",
        category = StudentCategory.NOTES_DOCUMENTS,
        description = "Turn pasted slide bullets or syllabus handouts into one-page exam-ready study sheets.",
        defaultCreditCost = 2,
        supportsImageInput = true,
        inputs = listOf(
            ToolInputField("slides", "Paste Slide Text or Handout", "Paste bullet text from lecture slides or upload slide photo", InputType.MULTILINE, isRequired = false),
            ToolInputField("course", "Course Name", "e.g., Operating Systems CS301", InputType.TEXT)
        ),
        systemPrompt = "You are an academic note distiller. Turn fragmented slide bullets into coherent, connected prose and definitions without inventing facts.",
        userPromptTemplate = "Condense these {{course}} lecture slides into a clean 1-page study sheet:\n{{slides}}\nInclude: Big Picture Summary, Connected Explanations for Bullet Fragments, Key Terms, and Likely Exam Focus."
    ),
    StudentToolDefinition(
        id = "student_glossary_extractor",
        name = "Textbook Glossary & Key-Terms Builder",
        category = StudentCategory.NOTES_DOCUMENTS,
        description = "Extract every technical term from your study text and generate crisp definitions with examples.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("text", "Paste Textbook Chapter or Notes", "Paste study text to extract glossary from", InputType.MULTILINE)
        ),
        systemPrompt = "You are an encyclopedia editor for students. Define terms accurately in plain language with one concrete example each.",
        userPromptTemplate = "Extract a complete A-Z Glossary from this text:\n{{text}}\nFormat each entry with Term, Plain Definition, Context Example, and Related Terms."
    ),

    // =========================================================================
    // LANGUAGE LEARNING (+7 = 10 total)
    // =========================================================================
    StudentToolDefinition(
        id = "student_speaking_roleplay",
        name = "Language Conversation Roleplay",
        category = StudentCategory.LANGUAGE_LEARNING,
        description = "Practice real-world dialogues (interview, travel, cafe, class) in your target language.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("lang", "Target Language", "e.g., English, Spanish, French, Hindi, Japanese", InputType.TEXT, defaultValue = "English"),
            ToolInputField("scenario", "Conversation Scenario", "e.g., Introducing yourself at a university orientation", InputType.TEXT),
            ToolInputField("level", "CEFR Level", type = InputType.SELECT, options = listOf("A1-A2 Beginner", "B1-B2 Intermediate", "C1 Advanced"), defaultValue = "B1-B2 Intermediate")
        ),
        systemPrompt = "You are a conversational language tutor. Provide realistic dialogues with natural phrasing, translations, and cultural politeness notes.",
        userPromptTemplate = "Create a {{level}} conversation practice script in {{lang}} for: '{{scenario}}'.\nInclude: 8-turn dialogue (Target Language + English Translation), Key Useful Phrases, and 3 Open Prompts for the student to reply to."
    ),
    StudentToolDefinition(
        id = "student_pronunciation_coach",
        name = "Pronunciation & Phonetics Guide",
        category = StudentCategory.LANGUAGE_LEARNING,
        description = "Learn how to pronounce tricky academic, foreign, or technical words with syllable stress & IPA.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("words", "Words or Phrases to Pronounce", "e.g., Epitome, Bourgeois, Stochastic, Anemone", InputType.MULTILINE),
            ToolInputField("lang", "Language", "e.g., English, French, German", InputType.TEXT, defaultValue = "English")
        ),
        systemPrompt = "You are a phonetics & diction coach. Break words into stressed syllables, intuitive sound-alikes, and IPA.",
        userPromptTemplate = "Provide a pronunciation & stress guide in {{lang}} for:\n{{words}}\nFor each word give: Syllable Breakdown (CAPS on stress), Sound-Alike Guide, Common Mispronunciation Trap, and a Practice Sentence."
    ),
    StudentToolDefinition(
        id = "student_idioms_collocations",
        name = "Idioms, Phrasal Verbs & Fluency",
        category = StudentCategory.LANGUAGE_LEARNING,
        description = "Master natural expressions, phrasal verbs, and academic collocations with usage nuance.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Theme or Expression", "e.g., Academic writing transitions, Workplace idioms, 'Break' phrasal verbs", InputType.TEXT)
        ),
        systemPrompt = "You are an ESL/fluency linguist. Clarify formal vs informal register and provide natural example sentences.",
        userPromptTemplate = "Teach 10 essential idioms / collocations / phrasal verbs around: '{{topic}}'.\nInclude: Meaning, Register (Formal/Informal), Natural Example, and a 5-item Fill-in-the-Blank Quiz."
    ),
    StudentToolDefinition(
        id = "student_hindi_regional_tutor",
        name = "Hindi, Urdu & Regional Script Tutor",
        category = StudentCategory.LANGUAGE_LEARNING,
        description = "Practice grammar, sandhi, muhavare, letter writing, and clean bilingual explanations.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("lang", "Language", type = InputType.SELECT, options = listOf("Hindi (हिंदी)", "Urdu (اردو)", "Marathi", "Gujarati", "Tamil", "Bengali"), defaultValue = "Hindi (हिंदी)"),
            ToolInputField("task", "Topic, Essay, or Grammar Question", "e.g., Samas/Sandhi rules, Formal application letter, Muhavare", InputType.MULTILINE)
        ),
        systemPrompt = "You are an experienced Indian languages teacher. Provide accurate script spelling, transliteration where helpful, and clear grammar explanations.",
        userPromptTemplate = "Language: {{lang}}\nStudent topic/request:\n{{task}}\nGive clear examples in authentic script + plain explanation + 3 practice exercises."
    ),
    StudentToolDefinition(
        id = "student_academic_vocabulary_builder",
        name = "Academic & GRE/IELTS Vocabulary Builder",
        category = StudentCategory.LANGUAGE_LEARNING,
        description = "Learn high-utility academic words via roots, prefixes, synonyms, and real context sentences.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("focus", "Word List, Root, or Exam Target", "e.g., IELTS Band 8 essay words, Greek/Latin roots, Words for 'evaluate'", InputType.TEXT)
        ),
        systemPrompt = "You are a lexical coach. Teach word families, nuances between near-synonyms, and contextual usage instead of dry rote lists.",
        userPromptTemplate = "Build a high-retention vocabulary study pack for: '{{focus}}'.\nCover 10 words with: Root/Etymology, Definition, Nuance vs Similar Word, Academic Sentence, and Quick Recall Mini-Quiz."
    ),
    StudentToolDefinition(
        id = "student_sentence_structure_fixer",
        name = "Sentence Clarity & Syntax Workshop",
        category = StudentCategory.LANGUAGE_LEARNING,
        description = "Fix run-on sentences, dangling modifiers, passive voice overuse, and awkward phrasing.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("sentences", "Paste Sentences to Improve", "Paste 1-10 sentences to analyze", InputType.MULTILINE)
        ),
        systemPrompt = "You are a syntax & editing instructor. Show side-by-side Before/After fixes and teach the exact grammatical principle.",
        userPromptTemplate = "Diagnose and improve the sentence structure of:\n{{sentences}}\nFor each fix, explain the grammar/style rule (e.g., comma splice, parallelism, active voice)."
    ),
    StudentToolDefinition(
        id = "student_listening_script_trainer",
        name = "Dictation & Comprehension Script Trainer",
        category = StudentCategory.LANGUAGE_LEARNING,
        description = "Generate leveled reading/listening scripts with comprehension questions and answer keys.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("lang", "Language", "e.g., English, French, Spanish, German", InputType.TEXT, defaultValue = "English"),
            ToolInputField("theme", "Topic & Level", "e.g., B1 technology news story", InputType.TEXT)
        ),
        systemPrompt = "You are a language curriculum author. Write engaging leveled passages paired with vocabulary glossaries and comprehension questions.",
        userPromptTemplate = "Write a leveled study passage in {{lang}} about '{{theme}}'.\nInclude: Passage, Key Vocabulary List, 5 Comprehension Questions, and Answer Key."
    ),

    // =========================================================================
    // CODING EDUCATION (+9 = 10 total)
    // =========================================================================
    StudentToolDefinition(
        id = "student_dsa_visualizer",
        name = "Data Structures & Algorithms Tutor",
        category = StudentCategory.CODING_EDUCATION,
        description = "Step through arrays, trees, graphs, recursion, and dynamic programming with ASCII traces.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("topic", "Algorithm or Data Structure", "e.g., Dijkstra's Algorithm, Binary Tree Traversals, 0/1 Knapsack DP", InputType.TEXT),
            ToolInputField("lang", "Language", type = InputType.SELECT, options = listOf("Python", "Java", "Kotlin", "C++"), defaultValue = "Python")
        ),
        systemPrompt = "You are a computer science algorithms professor. Walk through dry-run tables, base cases, invariants, and clean code.",
        userPromptTemplate = "Teach '{{topic}}' using {{lang}}.\nInclude: Core Intuition, ASCII Dry-Run Trace on a concrete sample input, Clean Annotated Code, Edge Cases, and Time/Space Complexity."
    ),
    StudentToolDefinition(
        id = "student_sql_query_coach",
        name = "SQL & Database Query Coach",
        category = StudentCategory.CODING_EDUCATION,
        description = "Learn SELECT, JOINs, GROUP BY, subqueries, and normalization with sample table traces.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("question", "SQL Goal or Schema Question", "e.g., Find top 3 students per department using window functions", InputType.MULTILINE)
        ),
        systemPrompt = "You are a database systems professor. Write standard ANSI SQL, trace how rows flow through FROM -> WHERE -> GROUP BY -> HAVING -> SELECT, and avoid destructive commands.",
        userPromptTemplate = "Teach and solve this SQL task:\n{{question}}\nInclude: Mini Sample Table, Step-by-Step Query Execution Order, Final SQL Query, and Common JOIN Pitfall."
    ),
    StudentToolDefinition(
        id = "student_complexity_analyzer",
        name = "Time & Space Complexity Analyzer",
        category = StudentCategory.CODING_EDUCATION,
        description = "Compute Big-O, Theta, and Omega complexity for loops, recursion trees, and data structures.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("code", "Paste Function or Recurrence Relation", "e.g., T(n) = 2T(n/2) + n, or nested loop snippet", InputType.MULTILINE)
        ),
        systemPrompt = "You are an algorithms TA. Derive Big-O rigorously by counting operations or drawing recursion trees / Master Theorem cases.",
        userPromptTemplate = "Analyze the Time & Space complexity of:\n{{code}}\nShow: Operation Count / Recurrence Steps, Best/Average/Worst Case, Auxiliary Space (including call stack), and Optimization Idea."
    ),
    StudentToolDefinition(
        id = "student_git_github_coach",
        name = "Git & GitHub Workflow Tutor",
        category = StudentCategory.CODING_EDUCATION,
        description = "Understand branching, merging, rebasing, resolving merge conflicts, and clean PR habits.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("situation", "Git Scenario or Problem", "e.g., Undo last commit safely, resolve merge conflict, create feature PR", InputType.MULTILINE)
        ),
        systemPrompt = "You are a software engineering mentor. Explain safe non-destructive Git workflows first and warn clearly before commands that rewrite history.",
        userPromptTemplate = "Explain how to handle this Git/GitHub scenario safely:\n{{situation}}\nInclude: Concept Diagram, Exact Safe Commands Step-by-Step, How to Verify Status, and Recovery Tip."
    ),
    StudentToolDefinition(
        id = "student_oop_design_tutor",
        name = "OOP & Design Patterns Tutor",
        category = StudentCategory.CODING_EDUCATION,
        description = "Master encapsulation, inheritance, SOLID principles, and practical design patterns.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "OOP Concept or Pattern", "e.g., Polymorphism vs Interface, Strategy Pattern, SOLID with Library App", InputType.TEXT),
            ToolInputField("lang", "Language", type = InputType.SELECT, options = listOf("Kotlin", "Java", "Python", "C++"), defaultValue = "Kotlin")
        ),
        systemPrompt = "You are a software architecture educator. Explain why an abstraction exists before showing clean idiomatic code.",
        userPromptTemplate = "Teach '{{topic}}' in {{lang}}.\nInclude: Real-World Problem It Solves, UML/Class Relationship Outline, Clean Example Code, and Over-Engineering Warning."
    ),
    StudentToolDefinition(
        id = "student_android_kotlin_mentor",
        name = "Android & Kotlin Compose Mentor",
        category = StudentCategory.CODING_EDUCATION,
        description = "Learn Jetpack Compose, StateFlow, ViewModel, Coroutines, and Material 3 best practices.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("question", "Android / Kotlin Topic or Error", "e.g., State hoisting in Compose, Flow vs LiveData, Coroutines launch vs async", InputType.MULTILINE)
        ),
        systemPrompt = "You are a senior Android Kotlin engineer mentoring students. Teach modern Compose + ViewModel + StateFlow + Coroutines idioms.",
        userPromptTemplate = "Help an Android student understand:\n{{question}}\nProvide: Core Mental Model, Idiomatic Kotlin/Compose Example, Lifecycle Pitfalls to Avoid, and Next Concept to Practice."
    ),
    StudentToolDefinition(
        id = "student_python_practice_coach",
        name = "Python & Data Fundamentals Coach",
        category = StudentCategory.CODING_EDUCATION,
        description = "Practice Pythonic idioms, list comprehensions, file handling, NumPy/Pandas basics, and OOP.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Python Topic or Code", "e.g., Dictionaries & comprehension, Pandas groupby, Decorators", InputType.MULTILINE)
        ),
        systemPrompt = "You are a Python instructor. Write clean PEP-8 compliant Python with clear type hints and interactive practice exercises.",
        userPromptTemplate = "Teach this Python topic:\n{{topic}}\nInclude: Clear Concept Breakdown, Clean Python 3 Example, Common Beginner Pitfall, and 2 Mini Coding Exercises."
    ),
    StudentToolDefinition(
        id = "student_web_dev_tutor",
        name = "Web Dev (HTML/CSS/JS/React) Tutor",
        category = StudentCategory.CODING_EDUCATION,
        description = "Understand flexbox/grid layouts, async JavaScript, DOM events, REST APIs, and React state.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("topic", "Web Development Topic", "e.g., CSS Grid vs Flexbox, async/await Promises, React useEffect", InputType.MULTILINE)
        ),
        systemPrompt = "You are a modern full-stack web instructor. Explain browser behavior clearly with accessible HTML/CSS/JS examples.",
        userPromptTemplate = "Explain this Web Dev topic:\n{{topic}}\nProvide: Visual Mental Model, Clean Minimal Example, Browser Debugging Tip, and Security/Accessibility Note."
    ),
    StudentToolDefinition(
        id = "student_coding_challenge_hints",
        name = "Competitive Coding Hint Mentor",
        category = StudentCategory.CODING_EDUCATION,
        description = "Get progressive hints (Brute Force -> Optimization -> Edge Cases) instead of instant spoilers.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("problem", "Coding Problem Description", "Paste the LeetCode/Codeforces-style prompt & constraints", InputType.MULTILINE)
        ),
        systemPrompt = "You are an algorithmic problem-solving coach. Give progressive hints (Hint 1: Naive, Hint 2: Bottleneck, Hint 3: Data Structure/Invariant) so the student learns to derive the optimal solution.",
        userPromptTemplate = "Provide a 3-tier Hint Guide for:\n{{problem}}\nInclude: Constraints Analysis, Hint 1 (Brute Force), Hint 2 (Key Observation), Hint 3 (Optimal Approach Sketch), and Tricky Edge Cases."
    ),

    // =========================================================================
    // RESEARCH AND PROJECTS (+2 = 10 total)
    // =========================================================================
    StudentToolDefinition(
        id = "student_capstone_project_planner",
        name = "Capstone & Final-Year Project Planner",
        category = StudentCategory.RESEARCH_PROJECTS,
        description = "Turn a project idea into problem statement, system architecture, sprints, and evaluation metrics.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("idea", "Capstone / Final-Year Project Idea", "e.g., AI-assisted campus energy monitor", InputType.MULTILINE),
            ToolInputField("duration", "Semester Timeline", "e.g., 12 weeks", InputType.TEXT, defaultValue = "12 weeks")
        ),
        systemPrompt = "You are a university engineering & research capstone advisor. Scope projects realistically for a student team within their timeline.",
        userPromptTemplate = "Build a {{duration}} Capstone Blueprint for:\n{{idea}}\nInclude: Problem Statement, Objectives & Scope Boundaries, Architecture Diagram, Weekly Sprint Plan, and Evaluation Criteria."
    ),
    StudentToolDefinition(
        id = "student_abstract_poster_coach",
        name = "Research Abstract & Poster Designer",
        category = StudentCategory.RESEARCH_PROJECTS,
        description = "Write crisp IMRAD abstracts and structure academic conference/symposium posters.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("summary", "Your Real Project Findings & Method", "Summarize your objective, method, real results, and conclusion", InputType.MULTILINE)
        ),
        systemPrompt = "You are an academic conference coach. Structure concise IMRAD abstracts strictly from provided student findings without fabricating results or p-values.",
        userPromptTemplate = "Draft a 250-word IMRAD Abstract & Symposium Poster Layout based ONLY on these real findings:\n{{summary}}\nFlag any missing details the student needs to fill in."
    ),

    // =========================================================================
    // CAREER AND SKILLS (+5 = 10 total)
    // =========================================================================
    StudentToolDefinition(
        id = "student_linkedin_profile_coach",
        name = "Student LinkedIn & Headline Coach",
        category = StudentCategory.CAREER_SKILLS,
        description = "Craft a credible student headline, About section, and project bullets for internships.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("details", "Your Degree, Skills, Interests & Projects", "Share your real background and target internships", InputType.MULTILINE)
        ),
        systemPrompt = "You are a university career coach. Write authentic, non-buzzword LinkedIn profiles grounded strictly in real skills and projects.",
        userPromptTemplate = "Create 3 Headline options, a concise 'About' section, and Featured Project descriptions from:\n{{details}}"
    ),
    StudentToolDefinition(
        id = "student_scholarship_sop_coach",
        name = "Scholarship & SOP Essay Coach",
        category = StudentCategory.CAREER_SKILLS,
        description = "Outline authentic Statements of Purpose and scholarship essays highlighting your real journey.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("program", "Target Scholarship or Degree Program", "e.g., MS in Computer Science / Merit Scholarship", InputType.TEXT),
            ToolInputField("story", "Your Real Background, Motivation & Goals", "Describe academic milestones, challenges, and future plans", InputType.MULTILINE)
        ),
        systemPrompt = "You are an admissions writing advisor. Coach structure, specificity, and narrative arc without inventing achievements.",
        userPromptTemplate = "Design an authentic SOP / Scholarship Essay Outline + Opening Hook options for '{{program}}' using ONLY:\n{{story}}"
    ),
    StudentToolDefinition(
        id = "student_hackathon_pitch_coach",
        name = "Hackathon & Demo-Day Pitch Builder",
        category = StudentCategory.CAREER_SKILLS,
        description = "Structure a punchy 3-minute hackathon pitch with hook, live-demo script, and judge Q&A.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("project", "Hackathon Project & Tech Stack", "Describe problem, solution, and what actually works in your demo", InputType.MULTILINE)
        ),
        systemPrompt = "You are a startup & hackathon mentor. Keep pitches concise, honest about current prototype scope, and memorable.",
        userPromptTemplate = "Create a 3-Minute Demo-Day Pitch Script + Slide-by-Slide Outline + Top 5 Judge Q&A Prep for:\n{{project}}"
    ),
    StudentToolDefinition(
        id = "student_soft_skills_comm",
        name = "Email, Presentation & Team Communication",
        category = StudentCategory.CAREER_SKILLS,
        description = "Write polite, confident emails to professors, internship recruiters, and research mentors.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("situation", "Communication Goal", "e.g., Cold email a professor for research assistantship, Request extension politely", InputType.MULTILINE)
        ),
        systemPrompt = "You are an academic and workplace communication coach. Write concise, respectful, clear messages with editable placeholders.",
        userPromptTemplate = "Draft a clear, respectful message for:\n{{situation}}\nProvide: Subject Line options, Short Version, Detailed Version, and Etiquette Checklist."
    ),
    StudentToolDefinition(
        id = "student_freelance_starter_guide",
        name = "Student Skill-to-Freelance Planner",
        category = StudentCategory.CAREER_SKILLS,
        description = "Package coding, design, writing, or editing skills ethically into student-friendly freelance offers.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("skills", "Your Current Skills & Hours/Week", "e.g., Video editing + Canva, 6 hrs/week around classes", InputType.MULTILINE)
        ),
        systemPrompt = "You are a practical career mentor. Focus on ethical, realistic portfolio-building steps alongside academics without making guaranteed income claims.",
        userPromptTemplate = "Build a practical Skill Packaging & Portfolio Plan for a student with:\n{{skills}}\nInclude: 3 Clear Service Scopes, Sample Portfolio Pieces to Build First, Client Discovery Checklist, and Academic Time-Balance Guardrail."
    )
)
