package com.example.data

import com.example.model.InputType
import com.example.model.ToolCategory
import com.example.model.ToolDefinition
import com.example.model.ToolInputField
import com.example.model.ToolStatus

object ToolRegistry {

    val socialMediaTools = listOf(
        ToolDefinition(
            id = "social_caption_gen",
            name = "Social Media Caption Generator",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Generate catchy, viral captions tailored for Instagram, LinkedIn, X, and Facebook with tone control.",
            creditCost = 3,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("topic", "Topic or Content Theme", "e.g., Launching my new fitness routine", InputType.TEXT),
                ToolInputField("platform", "Platform", "", InputType.SELECT, listOf("Instagram", "LinkedIn", "X (Twitter)", "Facebook", "TikTok")),
                ToolInputField("tone", "Tone of Voice", "", InputType.SELECT, listOf("Casual & Relatable", "Professional & Insightful", "Humorous & Witty", "Inspiring & Energetic", "Urgent & Promotional"))
            ),
            systemPrompt = "You are an elite social media strategist. Craft 3 high-converting post captions optimized for the specified platform, complete with emojis, call to actions, and formatted for readability.",
            userPromptTemplate = "Platform: {platform}\nTopic: {topic}\nTone: {tone}\nGenerate 3 distinct, ready-to-post options."
        ),
        ToolDefinition(
            id = "insta_bio_gen",
            name = "Instagram Bio Generator",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Craft concise, high-converting bios with aesthetic formatting, bullet points, and strong CTAs.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("niche", "Your Niche / Profession", "e.g., Tech Founder, Vegan Chef, Fitness Coach", InputType.TEXT),
                ToolInputField("value_prop", "What Value Do You Provide?", "e.g., Helping 10k founders scale to 7 figures", InputType.TEXT),
                ToolInputField("cta", "Call to Action", "e.g., Download free guide below 👇", InputType.TEXT)
            ),
            systemPrompt = "You are an Instagram branding specialist. Create 4 aesthetic, punchy bios with emojis and clean line breaks that fit the 150-character limit.",
            userPromptTemplate = "Niche: {niche}\nValue Proposition: {value_prop}\nCTA: {cta}"
        ),
        ToolDefinition(
            id = "social_hashtag_gen",
            name = "Social Media Hashtag Generator",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Generate high-reach, low-competition, and niche-specific hashtags for maximum organic discovery.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("keywords", "Content Topic / Keywords", "e.g., Digital art, Procreate tutorial, cyberpunk aesthetic", InputType.TEXT),
                ToolInputField("platform", "Target Platform", "", InputType.SELECT, listOf("Instagram (30 tags)", "TikTok (5-7 tags)", "LinkedIn (3-5 tags)", "X / Twitter (2-3 tags)"))
            ),
            systemPrompt = "Generate grouped hashtags categorized by High Reach, Targeted Niche, and Community specific tags for maximum algorithmic visibility.",
            userPromptTemplate = "Topic: {keywords}\nPlatform: {platform}"
        ),
        ToolDefinition(
            id = "social_post_writer",
            name = "Social Media Post Writer",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Write comprehensive, persuasive social media posts structured for high dwell time and sharing.",
            creditCost = 4,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("topic", "What is your post about?", "e.g., Why remote work is the future of knowledge work", InputType.MULTILINE),
                ToolInputField("audience", "Target Audience", "e.g., Startup founders, engineers, HR managers", InputType.TEXT),
                ToolInputField("goal", "Goal of the Post", "", InputType.SELECT, listOf("Educate & Value", "Spark Discussion", "Lead Generation", "Storytelling"))
            ),
            systemPrompt = "Write an engaging, long-form post with a scroll-stopping hook, crisp body paragraphs, bullet takeaways, and an engagement prompt.",
            userPromptTemplate = "Topic: {topic}\nTarget Audience: {audience}\nGoal: {goal}"
        ),
        ToolDefinition(
            id = "insta_content_planner",
            name = "Instagram Content Planner",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Create a structured 7-day Instagram content plan with Reels, Carousels, and Stories.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("niche", "Your Niche & Account Handle", "e.g., @FitProStudio - Personal Training", InputType.TEXT),
                ToolInputField("focus", "Week's Primary Objective", "e.g., Promoting new summer workout challenge", InputType.TEXT)
            ),
            systemPrompt = "Provide a day-by-day 7-day Instagram schedule detailing content format (Reel, Carousel, Single Photo, Story), visual idea, caption hook, and audio recommendation.",
            userPromptTemplate = "Niche: {niche}\nWeekly Goal: {focus}"
        ),
        ToolDefinition(
            id = "fb_post_gen",
            name = "Facebook Post Generator",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Craft community-driven Facebook posts designed for group engagement, discussions, and shares.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("topic", "Post Topic / News", "e.g., Our community just reached 50,000 members", InputType.TEXT),
                ToolInputField("post_type", "Post Style", "", InputType.SELECT, listOf("Community Story", "Question / Poll Prompt", "Business Announcement", "Tips & Advice"))
            ),
            systemPrompt = "Generate an authentic Facebook post that drives high comment interaction and shares.",
            userPromptTemplate = "Topic: {topic}\nStyle: {post_type}"
        ),
        ToolDefinition(
            id = "linkedin_post_gen",
            name = "LinkedIn Post Generator",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Create viral, thought-leadership LinkedIn posts with short punchy lines and professional insights.",
            creditCost = 4,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("insight", "Key Lesson, Story or Insight", "e.g., What losing our biggest client taught us about retention", InputType.MULTILINE),
                ToolInputField("framework", "Structure Framework", "", InputType.SELECT, listOf("Story + Moral + 3 Takeaways", "Contrarian Opinion + Data", "Before vs After Transformation", "Step-by-step Framework"))
            ),
            systemPrompt = "Write a top 1% LinkedIn creator post: first 2 lines must stop the scroll before the 'see more' button, single-sentence formatting, insightful takeaways, no fluff.",
            userPromptTemplate = "Core Insight: {insight}\nStructure: {framework}"
        ),
        ToolDefinition(
            id = "x_post_gen",
            name = "X Post & Thread Generator",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Write viral single tweets or multi-part threads with high repost appeal and character optimization.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("topic", "Thread or Tweet Subject", "e.g., 7 AI tools that will save you 20 hours every week", InputType.TEXT),
                ToolInputField("format", "Format", "", InputType.SELECT, listOf("Single Punchy Tweet (<280 chars)", "5-Tweet Viral Thread", "10-Tweet In-Depth Breakdown"))
            ),
            systemPrompt = "Write high-signal, zero-fluff content for X (Twitter). Every tweet must deliver standalone value. Use crisp hooks and punchy syntax.",
            userPromptTemplate = "Subject: {topic}\nFormat: {format}"
        ),
        ToolDefinition(
            id = "comment_reply_assistant",
            name = "Social Media Comment Reply Assistant",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Generate thoughtful, brand-aligned replies to comments, positive feedback, and criticisms.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("comment", "User Comment to Reply To", "e.g., Is this suitable for complete beginners who have no tech background?", InputType.MULTILINE),
                ToolInputField("tone", "Reply Stance", "", InputType.SELECT, listOf("Warm & Welcoming", "Professional & Informative", "Playful & Friendly", "Polite Conflict Resolution"))
            ),
            systemPrompt = "Provide 3 alternative response options for social media moderation that build loyalty and rapport.",
            userPromptTemplate = "Comment: {comment}\nDesired Stance: {tone}"
        ),
        ToolDefinition(
            id = "content_calendar_gen",
            name = "Social Media Content Calendar",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Generate a comprehensive 30-day content calendar with themes, post types, and publishing cadence.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("business_type", "Industry / Business", "e.g., Organic skincare e-commerce brand", InputType.TEXT),
                ToolInputField("platforms", "Active Channels", "e.g., Instagram, TikTok, Pinterest", InputType.TEXT)
            ),
            systemPrompt = "Construct a strategic 30-day content calendar dividing content into 4 weekly sprints with pillars: Authority, Relatability, Education, and Conversion.",
            userPromptTemplate = "Brand/Niche: {business_type}\nChannels: {platforms}"
        ),
        ToolDefinition(
            id = "social_hook_gen",
            name = "Social Media Hook Generator",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Generate 10 irresistible opening hooks that stop scrollers and skyrocket watch time.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("subject", "Video or Post Subject", "e.g., How to save $1,000 every month on a modest salary", InputType.TEXT),
                ToolInputField("hook_type", "Psychological Angle", "", InputType.SELECT, listOf("FOMO & Curiosity", "Contrarian / Shock Factor", "Direct Solution to Pain Point", "Story & Confession"))
            ),
            systemPrompt = "Provide 10 powerful hooks categorized by psychological trigger, ready for Reels, TikToks, Shorts, and written posts.",
            userPromptTemplate = "Subject: {subject}\nAngle: {hook_type}"
        ),
        ToolDefinition(
            id = "carousel_content_creator",
            name = "Social Media Carousel Content Creator",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Slide-by-slide text and visual concept generator for high-swipe educational carousels.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("title", "Carousel Topic", "e.g., 5 Cognitive Biases That Affect Your Daily Spending", InputType.TEXT),
                ToolInputField("slides_count", "Number of Slides", "e.g., 7", InputType.NUMBER)
            ),
            systemPrompt = "Generate slide-by-slide blueprints including: Slide 1 (Cover Hook + Visual direction), Middle Slides (1 key insight + brief explanation each), Final Slide (Summary + Save/Share CTA).",
            userPromptTemplate = "Topic: {title}\nSlides: {slides_count}"
        ),
        ToolDefinition(
            id = "ad_copy_gen",
            name = "Social Media Ad Copy Generator",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Write high-converting advertising copy for Meta, Google, and TikTok ads using direct-response frameworks.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("product", "Product / Service Name", "e.g., Aerovant Cloud Productivity Suite", InputType.TEXT),
                ToolInputField("pain_point", "Core Problem It Solves", "e.g., Spending 15 hours a week managing fragmented marketing tools", InputType.TEXT),
                ToolInputField("offer", "Current Offer", "e.g., 14-day free trial + 50 free credits", InputType.TEXT)
            ),
            systemPrompt = "Create direct-response ad copy variations using PAS (Problem-Agitate-Solve) and AIDA (Attention-Interest-Desire-Action) frameworks with headlines and CTAs.",
            userPromptTemplate = "Product: {product}\nPain Point: {pain_point}\nOffer: {offer}"
        ),
        ToolDefinition(
            id = "campaign_planner",
            name = "Social Media Campaign Planner",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Architect end-to-end multi-channel marketing campaigns from teaser phase to launch and retargeting.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("goal", "Campaign Objective", "e.g., Black Friday product launch", InputType.TEXT),
                ToolInputField("timeline", "Campaign Duration", "e.g., 3 weeks (Teaser, Launch, Last Chance)", InputType.TEXT)
            ),
            systemPrompt = "Produce a detailed campaign roadmap covering Pre-Launch hype, Launch Week blitz, and Retargeting/Urgency phases with KPI targets.",
            userPromptTemplate = "Campaign Goal: {goal}\nTimeline: {timeline}"
        ),
        ToolDefinition(
            id = "trend_research_assistant",
            name = "Social Media Trend Research Assistant",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Analyze emerging viral formats, trending audio concepts, and narrative hooks in your niche.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("niche", "Your Industry / Market", "e.g., Sustainable fashion, AI SaaS, Specialty coffee", InputType.TEXT)
            ),
            systemPrompt = "Identify 5 trending content formats, meme templates, and audio hooks currently resonating on social media with actionable adaptations for the niche.",
            userPromptTemplate = "Niche: {niche}"
        ),
        ToolDefinition(
            id = "brand_voice_assistant",
            name = "Social Media Brand Voice Assistant",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Define your unique brand tone of voice guide, vocabulary do's and don'ts, and style rules.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("brand_name", "Brand Name", "e.g., Aerovant AI", InputType.TEXT),
                ToolInputField("attributes", "Key Brand Adjectives", "e.g., Futuristic, empowering, sharp, trustworthy", InputType.TEXT)
            ),
            systemPrompt = "Construct a comprehensive Brand Voice Guidelines document including Archetype, Tone Dimensions, Words to Embrace, Words to Avoid, and Before/After rewrite examples.",
            userPromptTemplate = "Brand: {brand_name}\nPersonality Attributes: {attributes}"
        ),
        ToolDefinition(
            id = "post_rewriter",
            name = "Social Media Post Rewriter",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Rewrite underperforming posts into viral, engaging, and polished versions with multiple tone options.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("original_post", "Paste Original Draft", "", InputType.MULTILINE),
                ToolInputField("target_tone", "Desired Vibe", "", InputType.SELECT, listOf("Punchy & Viral", "Sophisticated & Polished", "Casual & Humorous", "Story-driven"))
            ),
            systemPrompt = "Analyze the original draft, pinpoint weaknesses, and deliver 3 vastly improved rewrites optimized for retention and clicks.",
            userPromptTemplate = "Original Text:\n{original_post}\n\nDesired Vibe: {target_tone}"
        ),
        ToolDefinition(
            id = "engagement_analyzer",
            name = "Social Media Engagement Analyzer",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Analyze post metrics, audience retention signals, and receive tailored optimization suggestions.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("post_data", "Post Text & Current Results", "e.g., Reel got 1,200 views but only 12 likes and 1 share. Hook was...", InputType.MULTILINE)
            ),
            systemPrompt = "Perform a diagnostic critique on the post: Hook efficacy, pacing, audience payoff, and CTA clarity. Deliver 3 concrete improvements.",
            userPromptTemplate = "Data:\n{post_data}"
        ),
        ToolDefinition(
            id = "profile_analyzer",
            name = "Social Media Profile Analyzer",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Comprehensive audit of your bio, profile picture, highlight strategy, and pinned posts.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("profile_info", "Paste Bio, Link & Account Details", "e.g., Username: @techtrends, Bio: Sharing latest AI tools...", InputType.MULTILINE)
            ),
            systemPrompt = "Conduct a profile conversion audit: Clarity of offering, trust signals, CTA placement, aesthetic consistency, and recommend 5 instant fixes.",
            userPromptTemplate = "Profile Details:\n{profile_info}"
        ),
        ToolDefinition(
            id = "content_repurposer",
            name = "Multi-Platform Content Repurposer",
            category = ToolCategory.SOCIAL_MEDIA,
            description = "Transform one article, video script, or thread into tailored posts for X, LinkedIn, Instagram, and Newsletters.",
            creditCost = 5,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("source_content", "Source Content / Idea", "", InputType.MULTILINE)
            ),
            systemPrompt = "Take the source content and adapt it natively for: 1. A punchy LinkedIn Post; 2. A 3-tweet X sequence; 3. An Instagram Carousel slide concept; 4. A 2-sentence quick newsletter takeaway.",
            userPromptTemplate = "Source Content:\n{source_content}"
        )
    )

    val businessTools = listOf(
        ToolDefinition(
            id = "biz_plan_gen",
            name = "Business Plan Generator",
            category = ToolCategory.BUSINESS,
            description = "Generate an executive summary, market analysis, value proposition, and revenue model for your startup.",
            creditCost = 6,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("business_idea", "What is your business idea?", "e.g., On-demand electric vehicle charging subscription in urban hubs", InputType.MULTILINE),
                ToolInputField("target_market", "Target Market / Geography", "e.g., Metro city EV owners, fleet managers", InputType.TEXT)
            ),
            systemPrompt = "Draft a structured, investor-grade Business Plan outline containing Executive Summary, Market Need, Solution, Revenue Streams, Competitive Moat, and Go-To-Market roadmap.",
            userPromptTemplate = "Idea: {business_idea}\nMarket: {target_market}"
        ),
        ToolDefinition(
            id = "biz_name_gen",
            name = "Business Name Generator",
            category = ToolCategory.BUSINESS,
            description = "Brainstorm distinctive, brandable, and memorable names categorized by style with matching domain suggestions.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("keywords", "Keywords & Industry", "e.g., AI, aerospace, sleek, intelligent navigation", InputType.TEXT),
                ToolInputField("name_style", "Naming Style", "", InputType.SELECT, listOf("Futuristic & Modern", "Minimalist & Short", "Compound / Invented", "Classic & Authoritative"))
            ),
            systemPrompt = "Generate 15 creative brand names with rationales and .com availability suitability.",
            userPromptTemplate = "Keywords: {keywords}\nStyle: {name_style}"
        ),
        ToolDefinition(
            id = "biz_desc_writer",
            name = "Business Description Writer",
            category = ToolCategory.BUSINESS,
            description = "Write clear, persuasive company overviews for website landing pages, directories, and investor decks.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("company_name", "Company Name", "e.g., Aerovant Technologies", InputType.TEXT),
                ToolInputField("what_you_do", "Core Operations & Strengths", "e.g., Building next-gen autonomous drone delivery systems for medical supplies", InputType.MULTILINE)
            ),
            systemPrompt = "Provide 3 versions of the business description: 1. Elevator Pitch (25 words); 2. One-Paragraph Overview (100 words); 3. Comprehensive About Us section (250 words).",
            userPromptTemplate = "Company: {company_name}\nOperations: {what_you_do}"
        ),
        ToolDefinition(
            id = "biz_proposal_gen",
            name = "Business Proposal Generator",
            category = ToolCategory.BUSINESS,
            description = "Create winning client proposals covering project scope, deliverables, timeline, and pricing.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("client_name", "Client / Prospect Name", "e.g., Apex Global Logistics", InputType.TEXT),
                ToolInputField("service_offering", "Services / Deliverables", "e.g., End-to-end custom CRM migration and automated lead scoring pipeline", InputType.MULTILINE),
                ToolInputField("budget", "Estimated Budget / Retainer", "e.g., $15,000 one-time + $2,000/mo maintenance", InputType.TEXT)
            ),
            systemPrompt = "Structure a formal, persuasive client proposal: Problem Statement, Proposed Solution, Deliverables Checklist, Phased Timeline, Investment, and Next Steps.",
            userPromptTemplate = "Client: {client_name}\nDeliverables: {service_offering}\nBudget: {budget}"
        ),
        ToolDefinition(
            id = "pro_email_assistant",
            name = "Professional Email Assistant",
            category = ToolCategory.BUSINESS,
            description = "Draft concise, professional corporate emails for negotiations, follow-ups, inquiries, and pitches.",
            creditCost = 2,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("email_goal", "Purpose of the Email", "e.g., Asking for a contract revision deadline extension by 3 days", InputType.TEXT),
                ToolInputField("recipient", "Recipient Role", "e.g., External Legal Counsel, Hiring Manager, Enterprise Client", InputType.TEXT),
                ToolInputField("tone", "Tone", "", InputType.SELECT, listOf("Polite & Diplomatic", "Direct & Urgent", "Warm & Professional", "Assertive & Firm"))
            ),
            systemPrompt = "Generate a pristine, professional email with subject line options, respectful greeting, clear body, and action-oriented sign-off.",
            userPromptTemplate = "Goal: {email_goal}\nRecipient: {recipient}\nTone: {tone}"
        ),
        ToolDefinition(
            id = "product_desc_gen",
            name = "Product Description Generator",
            category = ToolCategory.BUSINESS,
            description = "Generate persuasive e-commerce and SaaS product descriptions highlighting emotional benefits and specifications.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("product_name", "Product Name", "e.g., Ergonomic AeroChair Pro", InputType.TEXT),
                ToolInputField("features", "Key Features / Specs", "e.g., Breathable mesh, lumbar support, 4D armrests, 10-year warranty", InputType.MULTILINE)
            ),
            systemPrompt = "Craft compelling product copy featuring a headline, benefit-driven story, bulleted specs, and high-conversion buy CTA.",
            userPromptTemplate = "Product: {product_name}\nSpecs: {features}"
        ),
        ToolDefinition(
            id = "marketing_strategy_gen",
            name = "Marketing Strategy Generator",
            category = ToolCategory.BUSINESS,
            description = "Formulate customer acquisition strategies across organic content, paid acquisition, and partnerships.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("product", "Product / Service", "e.g., B2B AI meeting summarizer", InputType.TEXT),
                ToolInputField("target_audience", "Ideal Customer Profile", "e.g., Product managers at 50-500 person tech companies", InputType.TEXT)
            ),
            systemPrompt = "Design a multi-tier GTM marketing strategy detailing Top of Funnel (Awareness), Middle of Funnel (Nurture), Bottom of Funnel (Conversion), and recommended channel mix.",
            userPromptTemplate = "Product: {product}\nAudience: {target_audience}"
        ),
        ToolDefinition(
            id = "market_research_assistant",
            name = "Market Research Assistant",
            category = ToolCategory.BUSINESS,
            description = "Synthesize industry market drivers, competitive forces, emerging trends, and risk factors.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("industry", "Industry / Vertical to Analyze", "e.g., Vertical SaaS for Dental Clinics in North America", InputType.TEXT)
            ),
            systemPrompt = "Perform a structured market research breakdown: Industry Size & Growth Drivers, Key Customer Pain Points, Competitive Landscape Dynamics, and Strategic Opportunities.",
            userPromptTemplate = "Industry: {industry}"
        ),
        ToolDefinition(
            id = "customer_persona_gen",
            name = "Customer Persona Generator",
            category = ToolCategory.BUSINESS,
            description = "Create vivid, actionable Ideal Customer Profiles (ICP) with demographics, psychographics, and objections.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("offering", "Your Offering", "e.g., High-end productivity workspace app for creators", InputType.TEXT)
            ),
            systemPrompt = "Develop a comprehensive Buyer Persona profile: Name/Title, Day in the Life, Primary Goals, Frustrations & Pain Points, Objections to Buying, and Trigger Events.",
            userPromptTemplate = "Offering: {offering}"
        ),
        ToolDefinition(
            id = "biz_report_gen",
            name = "Business Report Generator",
            category = ToolCategory.BUSINESS,
            description = "Summarize findings, metrics, and project status into executive-ready quarterly or monthly reports.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("title", "Report Topic", "e.g., Q3 Marketing Performance & CAC Analysis", InputType.TEXT),
                ToolInputField("notes", "Raw Metrics or Highlights", "e.g., Ad spend: $45k, New signups: 3,200, Blended CAC: $14.06, Best channel: LinkedIn", InputType.MULTILINE)
            ),
            systemPrompt = "Generate an executive report with: 1. Executive Summary; 2. Key Metrics Table / Highlights; 3. Qualitative Insights; 4. Risks & Roadblocks; 5. Recommended Action Items for next cycle.",
            userPromptTemplate = "Title: {title}\nData & Highlights:\n{notes}"
        )
    ) + AdvancedBusinessAITools.list

    val personalTools = listOf(
        ToolDefinition(
            id = "personal_daily_planner",
            name = "Personal Daily Planner",
            category = ToolCategory.PERSONAL,
            description = "Organize chaotic days into structured, realistic time-blocked schedules with energy management.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("tasks", "Tasks to Accomplish Today", "e.g., Finish deck, gym workout, doctor appointment at 2pm, reply to emails", InputType.MULTILINE),
                ToolInputField("work_hours", "Available Hours", "e.g., 9:00 AM to 6:00 PM", InputType.TEXT)
            ),
            systemPrompt = "Construct a high-productivity time-blocked daily schedule balancing deep work, shallow work, physical breaks, and buffer periods.",
            userPromptTemplate = "Tasks:\n{tasks}\nWork Hours: {work_hours}"
        ),
        ToolDefinition(
            id = "goal_planning_assistant",
            name = "Goal Planning Assistant",
            category = ToolCategory.PERSONAL,
            description = "Break big, overwhelming ambitions into concrete 30-60-90 day SMART milestones and weekly habits.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("goal", "What is your big goal?", "e.g., Run a half marathon in 6 months", InputType.TEXT),
                ToolInputField("current_state", "Where are you currently at?", "e.g., Can comfortably run 3km twice a week", InputType.TEXT)
            ),
            systemPrompt = "Transform the goal into a SMART framework with 30-day, 60-day, and 90-day benchmarks, plus 3 non-negotiable daily/weekly micro-habits.",
            userPromptTemplate = "Goal: {goal}\nCurrent Level: {current_state}"
        ),
        ToolDefinition(
            id = "personal_journal_assistant",
            name = "Personal Journal Assistant",
            category = ToolCategory.PERSONAL,
            description = "Guided reflection, gratitude prompts, and mood processing to cultivate clarity and mindfulness.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("feeling", "How was your day or what's on your mind?", "e.g., Feeling overwhelmed with project deadlines but grateful for a helpful coworker", InputType.MULTILINE)
            ),
            systemPrompt = "Respond with thoughtful empathetic reflection, 3 grounding questions to deepen clarity, and an uplifting perspective shift.",
            userPromptTemplate = "Thoughts:\n{feeling}"
        ),
        ToolDefinition(
            id = "personal_email_writer",
            name = "Email Writing Assistant",
            category = ToolCategory.PERSONAL,
            description = "Write clear, warm, or polite personal emails for landlords, schools, service providers, or friends.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("situation", "What do you need to communicate?", "e.g., Asking landlord to fix leaky faucet that has been dripping for a week", InputType.TEXT),
                ToolInputField("tone", "Tone", "", InputType.SELECT, listOf("Polite & Friendly", "Direct & Serious", "Warm & Casual", "Firm Request"))
            ),
            systemPrompt = "Write a well-mannered, clear personal email ensuring clarity of request and next steps.",
            userPromptTemplate = "Situation: {situation}\nTone: {tone}"
        ),
        ToolDefinition(
            id = "letter_writer",
            name = "Letter Writing Assistant",
            category = ToolCategory.PERSONAL,
            description = "Compose heartfelt personal letters, thank-you notes, recommendations, or formal notices.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("letter_type", "Type of Letter", "", InputType.SELECT, listOf("Thank You Note", "Letter of Recommendation", "Heartfelt Letter to Loved One", "Formal Notice / Resignation")),
                ToolInputField("details", "Key Memories or Details to Include", "", InputType.MULTILINE)
            ),
            systemPrompt = "Craft an expressive, beautifully worded letter suited for the specific occasion with genuine sentiment.",
            userPromptTemplate = "Type: {letter_type}\nKey Details: {details}"
        ),
        ToolDefinition(
            id = "language_practice_assistant",
            name = "Language Practice Assistant",
            category = ToolCategory.PERSONAL,
            description = "Practice foreign languages with conversational dialogues, vocabulary explanations, and grammar corrections.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("language", "Language you are learning", "e.g., Spanish, German, Japanese, French, Hindi, Urdu", InputType.TEXT),
                ToolInputField("level", "Your Proficiency", "", InputType.SELECT, listOf("Beginner (A1-A2)", "Intermediate (B1-B2)", "Advanced (C1-C2)")),
                ToolInputField("topic", "Topic to Practice", "e.g., Ordering food at a local restaurant", InputType.TEXT)
            ),
            systemPrompt = "Generate an interactive dialogue scenario in the target language with side-by-side English translations, key vocabulary highlights, and pronunciation/grammar tips.",
            userPromptTemplate = "Language: {language}\nLevel: {level}\nScenario: {topic}"
        ),
        ToolDefinition(
            id = "study_planner",
            name = "Personal Study Planner",
            category = ToolCategory.PERSONAL,
            description = "Build active recall and spaced-repetition exam revision schedules tailored to your syllabus.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("subject", "Subject or Exam", "e.g., Biology Semester Finals", InputType.TEXT),
                ToolInputField("topics", "Topics or Chapters to Cover", "e.g., Cell biology, Genetics, Human anatomy, Ecology", InputType.MULTILINE),
                ToolInputField("days_left", "Days Until Exam", "e.g., 14", InputType.NUMBER)
            ),
            systemPrompt = "Design an optimal study timeline utilizing the Feynman technique, active recall test days, and spaced repetition intervals.",
            userPromptTemplate = "Subject: {subject}\nTopics: {topics}\nDays: {days_left}"
        ),
        ToolDefinition(
            id = "travel_itinerary_planner",
            name = "Travel Itinerary Planner",
            category = ToolCategory.PERSONAL,
            description = "Create unforgettable day-by-day travel itineraries with local food spots, sights, and logistical tips.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("destination", "Destination City / Country", "e.g., Tokyo, Japan", InputType.TEXT),
                ToolInputField("duration", "Number of Days", "e.g., 5 days", InputType.TEXT),
                ToolInputField("travel_style", "Travel Vibe", "", InputType.SELECT, listOf("Cultural & Foodie", "Action-Packed Sightseeing", "Relaxed & Scenic", "Budget Backpacker"))
            ),
            systemPrompt = "Build a realistic, geographically grouped daily itinerary with Morning, Afternoon, and Evening activities, top culinary recommendations, and practical transit advice.",
            userPromptTemplate = "Destination: {destination}\nDuration: {duration}\nVibe: {travel_style}"
        ),
        ToolDefinition(
            id = "meeting_prep_assistant",
            name = "Meeting Preparation Assistant",
            category = ToolCategory.PERSONAL,
            description = "Prepare agendas, talking points, anticipated questions, and objectives before entering any meeting.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("meeting_topic", "Meeting Purpose", "e.g., Salary negotiation with manager", InputType.TEXT),
                ToolInputField("key_arguments", "Your Main Points or Achievements", "e.g., Led Q3 revamp, exceeded quota by 25%, added 3 new clients", InputType.MULTILINE)
            ),
            systemPrompt = "Deliver a sharp meeting prep briefing: 1. Target Outcome; 2. Opening Anchor Statement; 3. 3-Minute Structured Pitch; 4. Anticipated Pushback & Confident Counters.",
            userPromptTemplate = "Topic: {meeting_topic}\nPoints: {key_arguments}"
        ),
        ToolDefinition(
            id = "task_organizer",
            name = "Personal Task Organizer",
            category = ToolCategory.PERSONAL,
            description = "Categorize your mental brain-dump using Eisenhower Matrix (Do, Schedule, Delegate, Eliminate).",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("brain_dump", "List all thoughts, chores, and tasks", "", InputType.MULTILINE)
            ),
            systemPrompt = "Organize all submitted items into the 4 Eisenhower Quadrants: 1. Urgent & Important (Do First); 2. Important, Not Urgent (Schedule); 3. Urgent, Not Important (Delegate/Batch); 4. Neither (Eliminate).",
            userPromptTemplate = "Tasks:\n{brain_dump}"
        ),
        ToolDefinition(
            id = "tool_smart_budget_planner",
            name = "Smart Budget & Expense Planner",
            category = ToolCategory.PERSONAL,
            description = "Calculate optimal monthly spending allocations, savings targets, and debt payoff strategies with AI financial coaching.",
            creditCost = 3,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("monthly_income", "Monthly Net Income (INR)", "e.g., 75000", InputType.TEXT),
                ToolInputField("major_expenses", "Major Monthly Expenses & Debts", "e.g., Rent 20000, Groceries 12000, EMI 10000, Utilities 4000", InputType.MULTILINE),
                ToolInputField("financial_goal", "Primary Financial Goal", "", InputType.SELECT, listOf("Build 6-Month Emergency Fund", "Aggressive Debt Payoff", "Maximize Savings & Investments", "Balanced Lifestyle Budgeting"))
            ),
            systemPrompt = "Act as an expert personal finance coach and certified financial planner. Provide a detailed 50/30/20 budget breakdown (Needs, Wants, Savings), category spending limits, actionable savings recommendations, and a debt liquidation timeline.",
            userPromptTemplate = "Income: ₹{monthly_income}\nExpenses:\n{major_expenses}\nGoal: {financial_goal}"
        )
    )

    val youtubeTools = listOf(
        ToolDefinition(
            id = "yt_title_gen",
            name = "YouTube SEO Title Generator",
            category = ToolCategory.YOUTUBE,
            description = "Generate 10 high-CTR, SEO-optimized video titles with curiosity gaps and keyword placement.",
            creditCost = 3,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("topic", "Video Topic / Content", "e.g., I built an autonomous AI agent in 24 hours", InputType.TEXT),
                ToolInputField("niche", "Niche / Category", "", InputType.SELECT, listOf("Tech & AI", "Gaming", "Vlog & Lifestyle", "Finance & Crypto", "Education / Tutorial", "Fitness"))
            ),
            systemPrompt = "Generate 10 YouTube titles categorized by format: Click-Magnet Hooks, Search-Optimized (SEO), and Story/Curiosity Gap. Keep under 60 characters for mobile display.",
            userPromptTemplate = "Topic: {topic}\nNiche: {niche}"
        ),
        ToolDefinition(
            id = "yt_desc_gen",
            name = "YouTube Description Generator",
            category = ToolCategory.YOUTUBE,
            description = "Write rich, SEO-friendly YouTube descriptions with timestamps, links section, and keyword clusters.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("title", "Video Title", "e.g., How to Master Jetpack Compose in 2026", InputType.TEXT),
                ToolInputField("summary", "Summary of Video Content", "e.g., We cover state management, custom layouts, animations, and architecture best practices.", InputType.MULTILINE)
            ),
            systemPrompt = "Write a complete YouTube description: 2-sentence hook above the 'Show More' fold, bulleted content overview, placeholder timestamps, social links section, and relevant hashtags.",
            userPromptTemplate = "Title: {title}\nSummary: {summary}"
        ),
        ToolDefinition(
            id = "yt_thumbnail_prompt",
            name = "YouTube Thumbnail Prompt Generator",
            category = ToolCategory.YOUTUBE,
            description = "Generate detailed image generation prompts and visual compositions for click-worthy thumbnails.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("video_concept", "Video Concept & Title", "e.g., Living on $1 a day in New York City", InputType.TEXT)
            ),
            systemPrompt = "Describe 3 distinct thumbnail visual concepts: 1. High Emotion Face + Single Element; 2. Bold Comparison Split-Screen; 3. Minimalist Intrigue. Include exact text overlay (max 3 words) and ready-to-use AI image prompt.",
            userPromptTemplate = "Video: {video_concept}"
        ),
        ToolDefinition(
            id = "yt_keyword_gen",
            name = "YouTube Keyword Generator",
            category = ToolCategory.YOUTUBE,
            description = "Discover high-volume search keywords and long-tail query variations for your video topic.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("seed_topic", "Core Topic", "e.g., Python web scraping tutorial", InputType.TEXT)
            ),
            systemPrompt = "List 20 targeted YouTube search keywords broken into: Broad Search Terms, Specific How-To Queries, and Long-Tail Problem Solvers.",
            userPromptTemplate = "Seed: {seed_topic}"
        ),
        ToolDefinition(
            id = "yt_tag_gen",
            name = "YouTube Tag Generator",
            category = ToolCategory.YOUTUBE,
            description = "Generate a comma-separated list of tags formatted for direct copy-paste into YouTube Studio.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("topic", "Video Title or Topic", "e.g., Best Budget Camera for YouTube in 2026", InputType.TEXT)
            ),
            systemPrompt = "Output a formatted comma-separated list of 25 relevant tags under the 500-character limit.",
            userPromptTemplate = "Topic: {topic}"
        ),
        ToolDefinition(
            id = "yt_hashtag_gen",
            name = "YouTube Hashtag Generator",
            category = ToolCategory.YOUTUBE,
            description = "Generate 3-5 high-relevance hashtags to feature right above your YouTube video title.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("topic", "Video Theme", "e.g., AI Coding Assistants Benchmark", InputType.TEXT)
            ),
            systemPrompt = "Provide the top 5 targeted hashtags for YouTube video metadata.",
            userPromptTemplate = "Topic: {topic}"
        ),
        ToolDefinition(
            id = "yt_script_gen",
            name = "YouTube Video Script Generator",
            category = ToolCategory.YOUTUBE,
            description = "Write full long-form YouTube video scripts with visual cues, retention hooks, and pacing.",
            creditCost = 6,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("topic", "Video Topic & Key Lessons", "e.g., 5 habits that transformed my coding speed", InputType.MULTILINE),
                ToolInputField("length", "Target Duration", "", InputType.SELECT, listOf("5-7 Minutes", "8-12 Minutes (Mid-rolls)", "15+ Minutes In-Depth"))
            ),
            systemPrompt = "Write a complete video script including [Visual Directions / B-Roll notes], Host Voiceover, Retention Re-hooks every 90 seconds, and Call to Action.",
            userPromptTemplate = "Topic: {topic}\nTarget Length: {length}"
        ),
        ToolDefinition(
            id = "yt_shorts_script_gen",
            name = "YouTube Shorts Script Generator",
            category = ToolCategory.YOUTUBE,
            description = "Create 30-60 second fast-paced vertical video scripts with seamless looping endings.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("idea", "Shorts Concept", "e.g., The secret reason airplanes don't fly over the Pacific", InputType.TEXT)
            ),
            systemPrompt = "Write a high-retention 45-second YouTube Shorts script: 0-3s Visual Shock Hook, Rapid Story Delivery, and a final line that loops seamlessly back into the opening sentence.",
            userPromptTemplate = "Idea: {idea}"
        ),
        ToolDefinition(
            id = "yt_idea_gen",
            name = "YouTube Video Idea Generator",
            category = ToolCategory.YOUTUBE,
            description = "Generate 10 fresh, highly clickable video concepts tailored to your channel's target audience.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("channel_niche", "Your Channel Niche", "e.g., Indie Game Development, Finance for Teens", InputType.TEXT)
            ),
            systemPrompt = "Deliver 10 compelling video ideas with working titles and packaging premises that have high viewer curiosity.",
            userPromptTemplate = "Niche: {channel_niche}"
        ),
        ToolDefinition(
            id = "yt_hook_gen",
            name = "YouTube Hook Generator",
            category = ToolCategory.YOUTUBE,
            description = "Craft the crucial first 30 seconds of your video to eliminate drop-off and maximize AVD.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("video_title", "Video Title & Premise", "e.g., I survived 7 days in a virtual reality headset", InputType.TEXT)
            ),
            systemPrompt = "Write 3 distinct opening hook scripts (first 30 seconds): 1. Action-First In Media Res; 2. Question & Stakes; 3. Teaser Preview. Eliminate all slow greetings.",
            userPromptTemplate = "Premise: {video_title}"
        ),
        ToolDefinition(
            id = "yt_intro_gen",
            name = "YouTube Intro Generator",
            category = ToolCategory.YOUTUBE,
            description = "Dynamic video introductions that state the value proposition clearly without boring channel intros.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("topic", "Video Topic", "e.g., Complete guide to building Android apps in Jetpack Compose", InputType.TEXT)
            ),
            systemPrompt = "Write 3 crisp 15-second intro scripts that hook the viewer, establish credibility, and preview the payoff.",
            userPromptTemplate = "Topic: {topic}"
        ),
        ToolDefinition(
            id = "yt_outro_gen",
            name = "YouTube Outro Generator",
            category = ToolCategory.YOUTUBE,
            description = "Effective video endings that bridge viewers seamlessly to your next video instead of causing drop-offs.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("next_video", "Next Recommended Video", "e.g., Watch my next video on advanced Kotlin Coroutines", InputType.TEXT)
            ),
            systemPrompt = "Write a high-converting outro script that avoids 'In conclusion' and directs viewers directly into clicking the next end-screen video card.",
            userPromptTemplate = "Next Video Recommendation: {next_video}"
        ),
        ToolDefinition(
            id = "yt_content_calendar",
            name = "YouTube Content Calendar",
            category = ToolCategory.YOUTUBE,
            description = "Plan an 8-week structured YouTube upload schedule balancing searchable and community videos.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("niche", "Channel Topic & Cadence", "e.g., Tech Reviews, 2 videos per week", InputType.TEXT)
            ),
            systemPrompt = "Design an 8-week production schedule balancing Hub, Hero, and Help content types.",
            userPromptTemplate = "Niche & Cadence: {niche}"
        ),
        ToolDefinition(
            id = "yt_channel_analyzer",
            name = "YouTube Channel Analyzer",
            category = ToolCategory.YOUTUBE,
            description = "Audit your channel banner, about page, playlist architecture, and packaging strategy.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("channel_data", "Channel Name, Description & Top Videos", "", InputType.MULTILINE)
            ),
            systemPrompt = "Provide a channel packaging audit: Positioning clarity, playlist funnel, banner value proposition, and 4 growth bottlenecks.",
            userPromptTemplate = "Channel Info:\n{channel_data}"
        ),
        ToolDefinition(
            id = "yt_competitor_analyzer",
            name = "YouTube Competitor Analyzer",
            category = ToolCategory.YOUTUBE,
            description = "Identify content gaps and out-position top competitors in your niche.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("competitors", "Competitor Channel Names or Video Titles", "", InputType.MULTILINE)
            ),
            systemPrompt = "Analyze competitor patterns: What topics perform well for them, what angles they missed, and 5 breakout opportunities for your channel.",
            userPromptTemplate = "Competitors:\n{competitors}"
        ),
        ToolDefinition(
            id = "yt_seo_checker",
            name = "YouTube Video SEO Checker",
            category = ToolCategory.YOUTUBE,
            description = "Score and review your Title, Description, and Tags before publishing to maximize search rank.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("title", "Proposed Title", "", InputType.TEXT),
                ToolInputField("description", "Proposed Description", "", InputType.MULTILINE),
                ToolInputField("tags", "Proposed Tags", "", InputType.TEXT)
            ),
            systemPrompt = "Provide an SEO Score (out of 100), identify keyword stuffing or missing search opportunities, and provide optimized revisions.",
            userPromptTemplate = "Title: {title}\nDescription: {description}\nTags: {tags}"
        ),
        ToolDefinition(
            id = "yt_playlist_optimizer",
            name = "YouTube Playlist Optimizer",
            category = ToolCategory.YOUTUBE,
            description = "Organize videos into binge-worthy playlists with search-optimized titles and descriptions.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("playlist_theme", "Playlist Theme & List of Videos", "", InputType.MULTILINE)
            ),
            systemPrompt = "Create optimized playlist titles, a 150-word search-friendly playlist description, and strategic video ordering for session time.",
            userPromptTemplate = "Theme & Videos:\n{playlist_theme}"
        ),
        ToolDefinition(
            id = "yt_chapters_gen",
            name = "YouTube Chapters Generator",
            category = ToolCategory.YOUTUBE,
            description = "Format timestamp chapters with engaging descriptive titles for YouTube scrubber bar.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("timeline_notes", "Paste rough notes or sections with rough times", "", InputType.MULTILINE)
            ),
            systemPrompt = "Format a clean, clickable 00:00 timestamp chapter list with click-worthy chapter labels that enhance navigation.",
            userPromptTemplate = "Notes:\n{timeline_notes}"
        ),
        ToolDefinition(
            id = "yt_comment_reply_assistant",
            name = "YouTube Comment Reply Assistant",
            category = ToolCategory.YOUTUBE,
            description = "Draft thoughtful community-building replies to top viewer comments and pinned comment prompts.",
            creditCost = 2,
            inputs = listOf(
                ToolInputField("comment", "Viewer Comment", "", InputType.TEXT)
            ),
            systemPrompt = "Provide 3 creator reply options: 1. Warm & Grateful; 2. Conversational Question; 3. Witty & Playful.",
            userPromptTemplate = "Comment: {comment}"
        ),
        ToolDefinition(
            id = "yt_script_quality_checker",
            name = "YouTube Script & Story Quality Checker",
            category = ToolCategory.YOUTUBE,
            description = "Critique script drafts for pacing, fluff, viewer retention drops, and narrative payoff.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("script_draft", "Paste Script Excerpt", "", InputType.MULTILINE)
            ),
            systemPrompt = "Perform a ruthless editor review: Highlight boring sections to cut, identify confusing explanations, and suggest stronger transitions.",
            userPromptTemplate = "Draft:\n{script_draft}"
        )
    )

    val advancedAiTools = listOf(
        ToolDefinition(
            id = "adv_research_verifier",
            name = "Advanced Research & Source Verifier",
            category = ToolCategory.ADVANCED,
            description = "Deep-dive academic and factual verification engine with structured citations, pros/cons, and evidence synthesis.",
            creditCost = 8,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("claim", "Topic or Claim to Investigate", "e.g., Efficacy of intermittent fasting on longevity in peer-reviewed trials", InputType.MULTILINE)
            ),
            systemPrompt = "Provide an objective, evidence-based synthesis. Break down Consensus, Counter-Arguments, Methodology constraints, and Conclusion.",
            userPromptTemplate = "Research Query:\n{claim}"
        ),
        ToolDefinition(
            id = "adv_presentation_builder",
            name = "AI Presentation Builder",
            category = ToolCategory.ADVANCED,
            description = "Generate complete slide decks with slide titles, visual descriptions, bullet points, and speaker notes.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("topic", "Presentation Topic & Purpose", "e.g., Pitching Series A funding for our AI Logistics platform", InputType.TEXT),
                ToolInputField("slides", "Number of Slides", "e.g., 10", InputType.NUMBER)
            ),
            systemPrompt = "Generate slide-by-slide deck outlines: Slide Headline, Visual / Chart layout recommendation, 3 concise bullets, and full Speaker Notes.",
            userPromptTemplate = "Topic: {topic}\nSlide Count: {slides}"
        ),
        ToolDefinition(
            id = "adv_document_workspace",
            name = "AI Document Workspace",
            category = ToolCategory.ADVANCED,
            description = "Draft formal specifications, whitepapers, policies, or comprehensive manuals with structured sections.",
            creditCost = 7,
            inputs = listOf(
                ToolInputField("doc_type", "Document Type", "", InputType.SELECT, listOf("Product Requirement Document (PRD)", "Technical Whitepaper", "Standard Operating Procedure (SOP)", "Company Policy")),
                ToolInputField("subject", "Subject & Scope", "", InputType.MULTILINE)
            ),
            systemPrompt = "Draft an authoritative, structured document with Executive Summary, Scope, Requirements, Procedures, and Acceptance Criteria.",
            userPromptTemplate = "Document Type: {doc_type}\nScope:\n{subject}"
        ),
        ToolDefinition(
            id = "adv_form_survey_builder",
            name = "AI Form & Survey Builder",
            category = ToolCategory.ADVANCED,
            description = "Design customer feedback, lead qualification, or research surveys with optimized question types.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("goal", "Survey Purpose", "e.g., Post-purchase customer onboarding survey for a SaaS product", InputType.TEXT)
            ),
            systemPrompt = "Generate a 10-question survey with Question text, Response Type (Multiple Choice, Rating Scale, Short Text), and rationale for each.",
            userPromptTemplate = "Survey Objective: {goal}"
        ),
        ToolDefinition(
            id = "adv_database_assistant",
            name = "AI Database Assistant",
            category = ToolCategory.ADVANCED,
            description = "Design relational or NoSQL database schemas, write optimized SQL queries, and index strategies.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("db_type", "Database Engine", "", InputType.SELECT, listOf("PostgreSQL", "Cloud Firestore (NoSQL)", "MySQL", "MongoDB")),
                ToolInputField("reqs", "Application Requirements", "e.g., Multi-tenant e-commerce with products, variants, orders, and inventory tracking", InputType.MULTILINE)
            ),
            systemPrompt = "Generate a production-grade schema definition with tables/collections, field types, primary/foreign keys, and recommended composite indexes.",
            userPromptTemplate = "Engine: {db_type}\nRequirements:\n{reqs}"
        ),
        ToolDefinition(
            id = "adv_api_doc_gen",
            name = "AI API Documentation Generator",
            category = ToolCategory.ADVANCED,
            description = "Generate clean, OpenAPI/Swagger-ready API documentation with request schemas, responses, and curl examples.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("endpoint_details", "Endpoint Details & Payloads", "e.g., POST /v1/billing/subscriptions with planId, paymentMethodId", InputType.MULTILINE)
            ),
            systemPrompt = "Format clear API documentation: Summary, URL & Method, Authentication, Request Headers, Body Parameters table, 200 OK Response JSON, Error Codes, and a Curl Example.",
            userPromptTemplate = "Endpoint Info:\n{endpoint_details}"
        ),
        ToolDefinition(
            id = "adv_app_prototype_planner",
            name = "AI App Prototype Planner",
            category = ToolCategory.ADVANCED,
            description = "Architect mobile/web applications with screen wireframe flows, tech stack choices, and feature roadmaps.",
            creditCost = 7,
            inputs = listOf(
                ToolInputField("app_concept", "App Idea & Core Features", "e.g., Peer-to-peer equipment rental app with in-app chat, deposits, and reviews", InputType.MULTILINE)
            ),
            systemPrompt = "Outline the complete App Architecture: Core User Personas, Screen-by-Screen Navigation Flow, Recommended Tech Stack, and 3-Phase MVP Build Roadmap.",
            userPromptTemplate = "Concept:\n{app_concept}"
        ),
        ToolDefinition(
            id = "adv_code_debugger",
            name = "AI Code Debugger & Test Generator",
            category = ToolCategory.ADVANCED,
            description = "Analyze buggy code snippets, identify root causes, provide clean fixes, and generate automated unit tests.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("language", "Language / Framework", "e.g., Kotlin (Jetpack Compose), TypeScript, Python", InputType.TEXT),
                ToolInputField("code", "Paste Code & Error Trace", "", InputType.MULTILINE)
            ),
            systemPrompt = "Diagnose the bug with precision: 1. Root Cause Explanation; 2. Corrected Code Snippet; 3. 2 Automated Unit Tests verifying the fix.",
            userPromptTemplate = "Language: {language}\nCode & Logs:\n{code}"
        ),
        ToolDefinition(
            id = "adv_ecommerce_optimizer",
            name = "AI E-commerce Listing Optimizer",
            category = ToolCategory.ADVANCED,
            description = "Optimize Amazon, Shopify, or Etsy product listings with search backend keywords and bullet benefits.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("platform", "Platform", "", InputType.SELECT, listOf("Amazon", "Shopify", "Etsy", "eBay")),
                ToolInputField("product", "Product Details", "e.g., Stainless steel insulated French press with double-wall filtration", InputType.MULTILINE)
            ),
            systemPrompt = "Craft an optimized e-commerce listing: SEO Title with character count, 5 Benefit-First Bullet Points, HTML-ready Product Description, and 20 Search Terms.",
            userPromptTemplate = "Platform: {platform}\nDetails:\n{product}"
        ),
        ToolDefinition(
            id = "adv_customer_support_kb",
            name = "AI Customer Support Knowledge Base",
            category = ToolCategory.ADVANCED,
            description = "Build a searchable FAQ and Help Center article library for common customer support tickets.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("service", "Company or Product Offering", "e.g., Aerovant Cloud AI Subscription", InputType.TEXT),
                ToolInputField("common_issues", "Key Common Inquiries", "e.g., How do credits renew? Can I cancel anytime? Where do I see invoices?", InputType.MULTILINE)
            ),
            systemPrompt = "Write 5 comprehensive Help Center articles with troubleshooting steps, step-by-step guides, and clear escalation policies.",
            userPromptTemplate = "Service: {service}\nInquiries:\n{common_issues}"
        ),
        ToolDefinition(
            id = "adv_data_dashboard_builder",
            name = "AI Data Dashboard Builder",
            category = ToolCategory.ADVANCED,
            description = "Design business metric dashboard wireframes, KPI scorecards, and chart visual recommendations.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("business_model", "Business Model & Primary Goals", "e.g., B2B SaaS with Monthly Recurring Revenue and Churn Tracking", InputType.TEXT)
            ),
            systemPrompt = "Specify a complete Analytics Dashboard layout: Top-line KPI Cards, Primary Visualizations (Line, Bar, Donut), Granular Data Table columns, and Alert triggers.",
            userPromptTemplate = "Business: {business_model}"
        ),
        ToolDefinition(
            id = "adv_multi_agent_orchestrator",
            name = "AI Multi-Agent Workflow Orchestrator",
            category = ToolCategory.ADVANCED,
            description = "Design autonomous multi-agent pipelines with role definitions, handoff protocols, and validation gates.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("workflow_goal", "Complex Workflow Objective", "e.g., Automated financial market news scraping, sentiment scoring, and executive briefing synthesis", InputType.MULTILINE)
            ),
            systemPrompt = "Design an end-to-end Multi-Agent Orchestration architecture: Agent 1 (Collector), Agent 2 (Analyzer), Agent 3 (Synthesizer), Agent 4 (Validator), detailing inputs/outputs and error fallback triggers.",
            userPromptTemplate = "Goal:\n{workflow_goal}"
        ),
        ToolDefinition(
            id = "adv_quantum_tech_scout",
            name = "Quantum & Deep Tech Trend Scout",
            category = ToolCategory.ADVANCED,
            description = "Analyze emerging quantum computing, nuclear fusion, biotechnology, and robotics breakthroughs with impact scoring.",
            creditCost = 8,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("domain", "Deep Tech Domain", "", InputType.SELECT, listOf("Quantum Computing & Cryptography", "Nuclear Fusion & Clean Energy", "Advanced Robotics & Humanoids", "Synthetic Biology & CRISPR")),
                ToolInputField("focus_question", "Specific Research Question", "e.g., Timeline to fault-tolerant error correction in superconducting qubits", InputType.TEXT)
            ),
            systemPrompt = "Provide an expert deep tech assessment: Current State of Technology, Major Bottlenecks, Key Research Labs, and 5-Year Commercialization Roadmap.",
            userPromptTemplate = "Domain: {domain}\nQuery: {focus_question}"
        ),
        ToolDefinition(
            id = "adv_cyber_threat_analyzer",
            name = "Cybersecurity Threat & Vulnerability Analyzer",
            category = ToolCategory.ADVANCED,
            description = "Analyze application security postures, OWASP Top 10 risks, attack vectors, and remediation hardening playbooks.",
            creditCost = 7,
            inputs = listOf(
                ToolInputField("system_architecture", "System Architecture & Stack", "e.g., Microservices on Kubernetes, Node.js API gateway, PostgreSQL database", InputType.MULTILINE),
                ToolInputField("concern", "Specific Security Concern", "e.g., Preventing unauthorized horizontal privilege escalation and SQL injection", InputType.TEXT)
            ),
            systemPrompt = "Perform a rigorous threat model analysis: Identify 4 critical attack vectors, CVSS severity ratings, defense-in-depth countermeasures, and code hardening rules.",
            userPromptTemplate = "Architecture:\n{system_architecture}\nConcern: {concern}"
        ),
        ToolDefinition(
            id = "adv_blockchain_smart_contract_auditor",
            name = "Smart Contract Security & Gas Optimizer",
            category = ToolCategory.ADVANCED,
            description = "Audit Solidity or Rust smart contract logic for re-entrancy, integer overflow, access control flaws, and gas efficiency.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("contract_code", "Paste Smart Contract Snippet or Logic", "", InputType.MULTILINE)
            ),
            systemPrompt = "Act as an elite Web3 security auditor. Review the code for vulnerabilities (re-entrancy, front-running, uninitialized storage), provide gas optimization suggestions, and supply secure patched code.",
            userPromptTemplate = "Contract Code:\n{contract_code}"
        ),
        ToolDefinition(
            id = "adv_global_tax_compliance_planner",
            name = "Global Tax & Regulatory Compliance Planner",
            category = ToolCategory.ADVANCED,
            description = "Analyze cross-border tax nexus, VAT/GST registration thresholds, transfer pricing rules, and entity structuring.",
            creditCost = 7,
            inputs = listOf(
                ToolInputField("business_model", "Business Model & Operating Jurisdictions", "e.g., US C-Corp selling digital SaaS globally with customers in EU, UK, and India", InputType.TEXT)
            ),
            systemPrompt = "Provide an international tax and compliance strategy: Permanent Establishment risks, digital services tax obligations, VAT/GST collection rules, and corporate structuring recommendations.",
            userPromptTemplate = "Business Profile: {business_model}"
        ),
        ToolDefinition(
            id = "adv_bio_health_protocol_synthesizer",
            name = "Biotech & Longevity Protocol Synthesizer",
            category = ToolCategory.ADVANCED,
            description = "Synthesize personalized, evidence-based sleep optimization, circadian rhythm, nutrition, and biomarker longevity protocols.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("health_goals", "Primary Health & Longevity Goals", "e.g., Optimize deep sleep, reduce hs-CRP inflammation, enhance cognitive endurance", InputType.MULTILINE)
            ),
            systemPrompt = "Synthesize an actionable longevity protocol: Sleep architecture hygiene, targeted nutritional supplements with dosages, resistance training parameters, and biomarker tracking frequency.",
            userPromptTemplate = "Goals:\n{health_goals}"
        ),
        ToolDefinition(
            id = "adv_autonomous_drone_flight_planner",
            name = "Autonomous Drone & UAV Flight Planner",
            category = ToolCategory.ADVANCED,
            description = "Calculate waypoint navigation routes, battery endurance margins, obstacle clearance altitudes, and telemetry profiles.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("mission_profile", "Mission Objectives & Environment", "e.g., 5km linear infrastructure inspection over mountainous terrain with 20mph crosswinds", InputType.MULTILINE)
            ),
            systemPrompt = "Generate a comprehensive UAV flight plan: Waypoint coordinates structure, altitude profile, battery reserve calculations, fail-safe Return-to-Launch triggers, and FAA regulatory compliance checks.",
            userPromptTemplate = "Mission Profile:\n{mission_profile}"
        ),
        ToolDefinition(
            id = "adv_algorithmic_trading_strategy",
            name = "Algorithmic Trading Strategy Backtester",
            category = ToolCategory.ADVANCED,
            description = "Design quantitative trading strategies, technical indicator formulas, risk management rules, and backtest simulation guides.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("strategy_premise", "Trading Strategy Core Idea", "e.g., Moving Average Crossover (EMA 50/200) with ATR volatility stop-loss on crypto perpetuals", InputType.MULTILINE)
            ),
            systemPrompt = "Architect a quantitative trading algorithm: Entry/Exit rules, Position sizing formula, Maximum Drawdown risk controls, and Python/Backtrader implementation outline.",
            userPromptTemplate = "Strategy Premise:\n{strategy_premise}"
        ),
        ToolDefinition(
            id = "adv_renewable_energy_grid_optimizer",
            name = "Renewable Energy Microgrid Optimizer",
            category = ToolCategory.ADVANCED,
            description = "Plan solar PV array sizing, wind turbine capacity, battery energy storage systems (BESS), and peak load balancing.",
            creditCost = 7,
            inputs = listOf(
                ToolInputField("load_specs", "Facility Energy Demand & Location", "e.g., Commercial manufacturing plant needing 500 kWh daily average with peak loads at 120 kW", InputType.TEXT)
            ),
            systemPrompt = "Design a renewable microgrid specification: Optimal Solar PV kW capacity, Battery Storage kWh sizing, inverter specifications, and grid-tied economic payback analysis.",
            userPromptTemplate = "Load & Location:\n{load_specs}"
        ),
        ToolDefinition(
            id = "adv_synthetic_biology_pathway",
            name = "Synthetic Biology & CRISPR Pathway Designer",
            category = ToolCategory.ADVANCED,
            description = "Design gene editing target sequences, vector plasmid constructs, promoter choices, and expression validation workflows.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("target_gene", "Target Organism & Metabolic Pathway", "e.g., Engineering E. coli to synthesize bioplastic precursor molecules via CRISPR-Cas9 knock-in", InputType.MULTILINE)
            ),
            systemPrompt = "Provide a synthetic biology protocol: Target gene selection, guide RNA design parameters, plasmid backbone selection, transformation protocol, and verification assay methods.",
            userPromptTemplate = "Objective:\n{target_gene}"
        ),
        ToolDefinition(
            id = "adv_neural_network_architecture_designer",
            name = "Neural Network Architecture Designer",
            category = ToolCategory.ADVANCED,
            description = "Design custom PyTorch/TensorFlow deep learning architectures with tensor dimensions, layer hyperparameters, and loss functions.",
            creditCost = 7,
            inputs = listOf(
                ToolInputField("task", "Machine Learning Task & Dataset", "e.g., Real-time 4K video super-resolution upscaling using generative adversarial networks", InputType.MULTILINE)
            ),
            systemPrompt = "Architect a deep learning model: Layer-by-layer topology specification, activation functions, tensor shape transformations, optimizer settings, and PyTorch code skeleton.",
            userPromptTemplate = "Task:\n{task}"
        ),
        ToolDefinition(
            id = "adv_space_orbital_mechanics_calculator",
            name = "Spacecraft Orbital Trajectory Calculator",
            category = ToolCategory.ADVANCED,
            description = "Calculate Delta-V budgets, Hohmann transfer orbits, inclination changes, and launch window timelines for interplanetary missions.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("mission_parameters", "Mission Origin & Destination", "e.g., Low Earth Orbit (LEO 400km) to Geostationary Transfer Orbit (GTO)", InputType.TEXT)
            ),
            systemPrompt = "Perform orbital mechanics calculations: Delta-V budget breakdown, semi-major axis formulas, burn duration estimates, and optimal launch window geometry.",
            userPromptTemplate = "Mission Parameters:\n{mission_parameters}"
        ),
        ToolDefinition(
            id = "adv_exoplanet_habitable_zone",
            name = "Exoplanet & Habitable Zone Analyzer",
            category = ToolCategory.ADVANCED,
            description = "Calculate stellar flux, circumstellar habitable zones, atmospheric greenhouse models, and biosignature retention for exoplanets.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("star_specs", "Host Star Mass & Luminosity", "e.g., K-type orange dwarf, 0.7 solar mass, 0.2 solar luminosity", InputType.TEXT)
            ),
            systemPrompt = "Compute astrobiology metrics: Inner/Outer habitable zone boundaries, tidal locking timescales, stellar wind stripping risks, and atmospheric retention indices.",
            userPromptTemplate = "Host Star Parameters:\n{star_specs}"
        ),
        ToolDefinition(
            id = "adv_fusion_plasma_confinement",
            name = "Nuclear Fusion Tokamak Plasma Stability Optimizer",
            category = ToolCategory.ADVANCED,
            description = "Model magnetic confinement, MHD instabilities, divertor heat flux limits, and auxiliary heating profiles for fusion reactors.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("tokamak_params", "Magnetic Field & Plasma Parameters", "e.g., Toroidal field 5.3 Tesla, plasma current 15 MA, ion temperature 15 keV", InputType.MULTILINE)
            ),
            systemPrompt = "Analyze plasma stability: Troyon beta limit calculations, edge localized mode (ELM) mitigation strategies, and Lawson criterion fusion triple product projections.",
            userPromptTemplate = "Tokamak Parameters:\n{tokamak_params}"
        ),
        ToolDefinition(
            id = "adv_brain_computer_interface",
            name = "Brain-Computer Interface Neural Signal Decoder",
            category = ToolCategory.ADVANCED,
            description = "Analyze invasive/non-invasive EEG/spike train neural signals, spike sorting algorithms, and motor imagery decoding models.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("neural_data", "Neural Recording Characteristics", "e.g., 1024-channel Utah array motor cortex spike trains during 3D cursor movement", InputType.TEXT)
            ),
            systemPrompt = "Design BCI decoding pipelines: Bandpass filtering, spike sorting feature extraction, Kalman filter kinematic decoding, and closed-loop latency optimization.",
            userPromptTemplate = "Neural Data Spec:\n{neural_data}"
        ),
        ToolDefinition(
            id = "adv_hyperloop_aerodynamic_drag",
            name = "Hyperloop Tube Aerodynamic & Vacuum Simulator",
            category = ToolCategory.ADVANCED,
            description = "Calculate Kantrowitz limit choking, compressible aerodynamic drag in low-pressure tubes, and magnetic levitation stability.",
            creditCost = 7,
            inputs = listOf(
                ToolInputField("tube_specs", "Tube Pressure & Pod Speed", "e.g., 100 Pa ambient pressure, pod velocity Mach 0.8 inside 4m diameter steel tube", InputType.TEXT)
            ),
            systemPrompt = "Perform hyperloop aerodynamic analysis: Compressor ratio requirements, choked flow pressure buildup ahead of pod, aerodynamic drag coefficient, and thermal dissipation.",
            userPromptTemplate = "Hyperloop Parameters:\n{tube_specs}"
        ),
        ToolDefinition(
            id = "adv_nanotech_molecular_docking",
            name = "Nanotechnology & Molecular Docking Predictor",
            category = ToolCategory.ADVANCED,
            description = "Simulate protein-ligand binding affinities, electrostatic surface potentials, and carbon nanotube lattice binding energies.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("molecule_specs", "Ligand & Target Receptor Specs", "e.g., Carbon nanotube functionalized with carboxyl groups targeting amyloid beta fibrils", InputType.MULTILINE)
            ),
            systemPrompt = "Predict molecular interaction energetics: Binding affinity (Delta G), hydrogen bond networks, steric hindrance bottlenecks, and conformational stability scoring.",
            userPromptTemplate = "Molecular Specs:\n{molecule_specs}"
        ),
        ToolDefinition(
            id = "adv_autonomous_swarm_robotics",
            name = "Autonomous Swarm Robotics Pathplanning",
            category = ToolCategory.ADVANCED,
            description = "Design decentralized consensus algorithms, collision avoidance flocking behaviors, and distributed formation control for UAV/UGV swarms.",
            creditCost = 7,
            inputs = listOf(
                ToolInputField("swarm_mission", "Swarm Scale & Environment", "e.g., 500 autonomous drones navigating dense urban obstacle field with GPS-denied localization", InputType.MULTILINE)
            ),
            systemPrompt = "Architect decentralized swarm control: Reynolds flocking rules (separation, alignment, cohesion), distributed consensus protocols, and collision-free trajectory generation.",
            userPromptTemplate = "Mission Spec:\n{swarm_mission}"
        ),
        ToolDefinition(
            id = "adv_deep_reasoning_engine",
            name = "Deep Reasoning & Problem Decomposer",
            category = ToolCategory.ADVANCED,
            description = "Break complex technical, strategic, or analytical problems into first-principles reasoning steps, edge cases, and verified conclusions.",
            creditCost = 6,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("problem", "Complex Problem or Question", "e.g., How should a multi-region fintech app guarantee zero double-spend during network partitions?", InputType.MULTILINE),
                ToolInputField("depth", "Reasoning Mode", "", InputType.SELECT, listOf("First-Principles Deep Dive", "Decision Matrix & Trade-offs", "Devil's Advocate Red-Team", "Step-by-Step Proof & Verification")),
                ToolInputField("constraints", "Constraints or Context", "e.g., Sub-200ms p99 latency, small engineering team, strict compliance", InputType.TEXT)
            ),
            systemPrompt = "You are a principal systems thinker and analytical strategist. Decompose the problem from first principles: 1) Problem Framing & Hidden Assumptions, 2) Step-by-Step Logical Breakdown, 3) Edge Cases & Failure Modes, 4) Trade-off Matrix, 5) Clear Final Recommendation & Action Plan.",
            userPromptTemplate = "Problem:\n{problem}\n\nReasoning Mode: {depth}\nConstraints: {constraints}"
        ),
        ToolDefinition(
            id = "adv_fullstack_system_architect",
            name = "Full-Stack System Architect",
            category = ToolCategory.ADVANCED,
            description = "Design production-ready system architecture, API contracts, database schemas, caching layers, and scaling plans for web & mobile apps.",
            creditCost = 7,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("product_spec", "Application / System Requirements", "e.g., Real-time collaborative AI design tool supporting 100k DAU on Android + Web", InputType.MULTILINE),
                ToolInputField("scale_tier", "Target Scale", "", InputType.SELECT, listOf("MVP (1k–10k users)", "Growth (10k–250k users)", "Hyper-Scale (1M+ users)")),
                ToolInputField("stack_pref", "Preferred Tech Stack", "e.g., Kotlin Compose, Firebase/Firestore, Node.js Cloud Functions, Redis", InputType.TEXT)
            ),
            systemPrompt = "Act as a Staff Cloud & Mobile Architect. Deliver a complete blueprint: High-Level Architecture Diagram (ASCII), Core Data Models & Indexes, REST/RPC API Contracts, Auth & Security Model, Bottlenecks & Scaling Playbook, and Cost Estimation.",
            userPromptTemplate = "Requirements:\n{product_spec}\n\nTarget Scale: {scale_tier}\nPreferred Stack: {stack_pref}"
        ),
        ToolDefinition(
            id = "adv_prompt_engineer_pro",
            name = "AI Prompt Engineer & Optimizer Pro",
            category = ToolCategory.ADVANCED,
            description = "Transform rough prompts into production-grade system prompts with few-shot examples, guardrails, JSON schemas, and evaluation tests.",
            creditCost = 5,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("raw_goal", "Draft Prompt or Use Case", "e.g., Extract invoice line items and GST tax details from messy OCR text with zero hallucinations", InputType.MULTILINE),
                ToolInputField("output_format", "Desired Output Format", "", InputType.SELECT, listOf("Strict JSON Schema", "Structured Markdown Report", "Step-by-Step Chain of Thought", "Concise Executive Bullets")),
                ToolInputField("target_model", "Target AI Capability", "", InputType.SELECT, listOf("General Reasoning LLM", "Coding & Debugging Agent", "Vision / Multimodal Analyzer", "Customer Support Assistant"))
            ),
            systemPrompt = "You are a Senior LLM Prompt Engineer. Produce: 1) Optimized System Prompt (role, rules, edge-case handling, anti-hallucination guardrails), 2) Structured User Prompt Template, 3) Strict Output Schema, 4) 2 High-Signal Few-Shot Examples, and 5) 5 Adversarial Eval Test Cases.",
            userPromptTemplate = "Use Case / Draft Prompt:\n{raw_goal}\n\nOutput Format: {output_format}\nTarget Capability: {target_model}"
        ),
        ToolDefinition(
            id = "adv_sql_nosql_optimizer",
            name = "SQL & NoSQL Query Optimizer",
            category = ToolCategory.ADVANCED,
            description = "Optimize slow PostgreSQL, MySQL, MongoDB, or Firestore queries with composite indexes, execution-plan analysis, and denormalization tips.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("query_or_schema", "Query, Collection Structure, or Slow Endpoint", "e.g., Firestore query filtering orders by status + createdAt across 500k documents", InputType.MULTILINE),
                ToolInputField("db_engine", "Database Engine", "", InputType.SELECT, listOf("Cloud Firestore (NoSQL)", "PostgreSQL", "MySQL", "MongoDB", "SQLite / Room"))
            ),
            systemPrompt = "Act as a Principal Database Performance Engineer. Analyze bottlenecks, provide rewritten optimized queries, exact composite index definitions, read/write cost reduction strategies, and pagination best practices.",
            userPromptTemplate = "Database Engine: {db_engine}\nQuery / Schema:\n{query_or_schema}"
        ),
        ToolDefinition(
            id = "adv_contract_risk_reviewer",
            name = "AI Contract & Policy Risk Reviewer",
            category = ToolCategory.ADVANCED,
            description = "Audit freelance agreements, SaaS terms, NDAs, or Play Store policies for hidden clauses, liability traps, and missing protections.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("clause_text", "Contract Clauses or Policy Summary", "e.g., Unlimited IP assignment, 90-day payment terms, unilateral termination without kill fee", InputType.MULTILINE),
                ToolInputField("your_role", "Your Role", "", InputType.SELECT, listOf("Founder / App Developer", "Freelancer / Agency", "Enterprise Buyer", "SaaS Vendor"))
            ),
            systemPrompt = "Act as a commercial contract risk analyst (include a brief disclaimer that this is informational analysis, not formal legal counsel). Highlight High/Medium/Low risk clauses, plain-English explanations, missing standard protections, and exact redline counter-language.",
            userPromptTemplate = "Role: {your_role}\nContract / Policy Details:\n{clause_text}"
        ),
        ToolDefinition(
            id = "adv_financial_unit_economics",
            name = "Startup Financial & Unit Economics Modeler",
            category = ToolCategory.ADVANCED,
            description = "Model CAC, LTV, AI API token/inference margins, subscription pricing tiers, break-even milestones, and 12-month cash runway.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("business_inputs", "Pricing, API Cost & Growth Assumptions", "e.g., SaaS Android app with ₹199 Pro plan, 5000 monthly credits, ₹28 avg AI cost/user, 40% free-to-paid conversion goal", InputType.MULTILINE),
                ToolInputField("horizon", "Projection Horizon", "", InputType.SELECT, listOf("12-Month Launch Forecast", "24-Month Scale Model", "Pricing Tier Sensitivity Matrix"))
            ),
            systemPrompt = "Act as a SaaS CFO & Financial Modeler. Build a clear unit-economics breakdown: Gross Margin per tier, AI Inference Cost Ceiling, CAC Payback Period, LTV:CAC Ratio, Break-Even User Count, Sensitivity Table (Conservative / Base / Upside), and Margin Protection Recommendations.",
            userPromptTemplate = "Horizon: {horizon}\nBusiness Inputs:\n{business_inputs}"
        ),
        ToolDefinition(
            id = "tool_ai_code_architect",
            name = "AI Code & Script Architect",
            category = ToolCategory.BUSINESS,
            description = "Generate robust, production-ready code in Kotlin, Python, JavaScript, SQL, React, or C++ with architecture notes and secure error-handling.",
            creditCost = 4,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("requirement", "Feature or Problem Description", "e.g., Create a secure token-bucket rate limiter in Kotlin with coroutines", InputType.MULTILINE),
                ToolInputField("language", "Target Language / Framework", "", InputType.SELECT, listOf("Kotlin / Jetpack Compose", "Python (FastAPI / Pandas)", "JavaScript / React", "SQL / Database Schema", "Node.js / Express", "C++ / Systems"))
            ),
            systemPrompt = "Act as a Principal Software Architect. Provide clean, secure, well-documented code with clean separation of concerns, input validation, and example test usage.",
            userPromptTemplate = "Language/Framework: {language}\nRequirement:\n{requirement}"
        )
    )

    val studioTools = listOf(
        ToolDefinition(
            id = "studio_voice_cloning",
            name = "AI Voice Cloning & Neural Synthesis Studio (PRO)",
            category = ToolCategory.STUDIOS,
            description = "Clone any voice instantly using free open-access neural audio APIs. Upload a 10s speaker sample, synthesize ultra-realistic speech in multiple languages with emotion conditioning.",
            creditCost = 10,
            isFeatured = true,
            isStudioMedia = true,
            inputs = listOf(
                ToolInputField("speaker_name", "Target Speaker / Voice Name", "e.g., Morgan Freeman Cinematic Voice / Custom Pro Profile", InputType.TEXT),
                ToolInputField("audio_sample_source", "Voice Training Sample URL / Audio Source", "e.g., https://example.com/speaker_sample.wav (or uploaded sample)", InputType.TEXT),
                ToolInputField("synthesis_script", "Text Script to Synthesize in Cloned Voice", "e.g., Welcome to Aerovant AI Tools. Experience zero-latency voice cloning powered by free open neural audio models.", InputType.MULTILINE),
                ToolInputField("emotion_preset", "Vocal Emotion & Accent", "", InputType.SELECT, listOf("Authoritative & Calm", "Expressive Storyteller", "Energetic & Upbeat", "Warm & Professional", "Cinematic Epic"))
            ),
            systemPrompt = "Act as an advanced neural audio cloning and speech synthesis engine. Process the reference audio vector characteristics, map fundamental pitch/formant profiles, and generate a precise phoneme-level synthesized voice script with audio spectrogram metadata.",
            userPromptTemplate = "Speaker: {speaker_name}\nAudio Reference: {audio_sample_source}\nEmotion: {emotion_preset}\nScript:\n{synthesis_script}"
        ),
        ToolDefinition(
            id = "studio_voice_synthesizer",
            name = "AI Voiceover & Speech Synthesizer",
            category = ToolCategory.STUDIOS,
            description = "Generate expressive voiceover scripts, emotional dialogue beats, and audio pacing guides with multi-speaker direction.",
            creditCost = 5,
            isFeatured = true,
            isStudioMedia = true,
            inputs = listOf(
                ToolInputField("script_topic", "Voiceover Script Topic / Context", "e.g., 60-second promotional commercial for high-end AI mobile app", InputType.MULTILINE),
                ToolInputField("voice_style", "Voice Vibe & Tone", "", InputType.SELECT, listOf("Cinematic Trailer Voice (Deep & Authoritative)", "Warm & Friendly Narrator", "Energetic Tech Reviewer", "Calm Meditation Guide", "Professional Corporate Explainer"))
            ),
            systemPrompt = "Act as a professional voice director and audio scriptwriter. Produce a broadcast-ready voiceover script with timestamp cues, pause indicators [pause 1s], vocal inflection tags (e.g., [emphatic], [warm smile]), and background music style notes.",
            userPromptTemplate = "Context: {script_topic}\nVoice Style: {voice_style}"
        ),
        ToolDefinition(
            id = "studio_music",
            name = "AI Music Studio",
            category = ToolCategory.STUDIOS,
            description = "Compose structured music blueprints, chord progressions, arrangement lyrics, and audio synthesis prompts.",
            creditCost = 8,
            isFeatured = true,
            isStudioMedia = true,
            inputs = listOf(
                ToolInputField("genre", "Music Genre", "", InputType.SELECT, listOf("Cyberpunk Synthwave", "Lo-Fi Beats", "Cinematic Orchestral", "Ambient Chill", "Energetic EDM", "Acoustic Pop")),
                ToolInputField("mood", "Mood & Emotion", "e.g., Melancholic yet hopeful, futuristic exploration", InputType.TEXT),
                ToolInputField("tempo", "Tempo & Key", "e.g., 120 BPM in D Minor", InputType.TEXT)
            ),
            systemPrompt = "Act as a master music producer and sound architect. Produce a complete song blueprint: Musical Key, BPM, Instrument Palette, Structural Breakdown (Intro, Verse, Chorus, Bridge, Outro), Chord Progressions, and Sound Design Synthesizer notes.",
            userPromptTemplate = "Genre: {genre}\nMood: {mood}\nTempo: {tempo}"
        ),
        ToolDefinition(
            id = "studio_video_editor",
            name = "AI Video Generator & Storyboard Studio",
            category = ToolCategory.STUDIOS,
            description = "Generate high-quality 1080p 30fps watermark-free HD MP4 videos (Multi-Scene Cinema AI, Gemini Pro, FLUX Realism/3D/Anime, AI Horde, or HF Wan 2.1/2.2).",
            creditCost = 10,
            isFeatured = true,
            isStudioMedia = true,
            inputs = listOf(
                ToolInputField("video_concept", "Video Storyline or Concept", "e.g., A lone astronaut discovers an ancient glowing crystalline monument on Europa", InputType.MULTILINE),
                ToolInputField(
                    "output_mode",
                    "Video Generation Engine",
                    "",
                    InputType.SELECT,
                    listOf(
                        "Real-Time 1080p MP4 (3-Scene Cinema AI)",
                        "Seedance 1.0 Cloud / 1080p Cinema MP4",
                        "Seedance Pro + Seedream 3-Scene 1080p MP4",
                        "Fast 1080p MP4 (Gemini Nano Banana Pro)",
                        "Free 1080p MP4 (FLUX Realism Cinema)",
                        "Free 1080p MP4 (FLUX 3D / Anime)",
                        "Free 1080p MP4 (AI Horde Unlimited)",
                        "Real MP4 Video (HF Wan 2.1/2.2)",
                        "Cinematic Storyboard Script"
                    )
                ),
                ToolInputField("aspect_ratio", "Aspect Ratio", "", InputType.SELECT, listOf("16:9 (Landscape)", "9:16 (Portrait / Reel)", "1:1 (Square)")),
                ToolInputField("style", "Visual Style", "", InputType.SELECT, listOf("Cinematic Photorealistic 8K", "Anime / Studio Ghibli", "3D Unreal Engine 5", "Vintage 35mm Film"))
            ),
            systemPrompt = "Design a multi-scene cinematic video storyboard with Scene Timings, Camera Directives (Pan, Tilt, Crane, Dolly), Prompt descriptions for video generation, and Sound/Dialogue design.",
            userPromptTemplate = "Concept: {video_concept}\nAspect: {aspect_ratio}\nStyle: {style}"
        ),
        ToolDefinition(
            id = "studio_thumbnail",
            name = "AI Thumbnail Studio",
            category = ToolCategory.STUDIOS,
            description = "Produce high-impact thumbnail designs and visual composition formulas with bold focal points.",
            creditCost = 5,
            isStudioMedia = true,
            inputs = listOf(
                ToolInputField("subject", "Primary Focus & Subject", "e.g., Shocked creator holding a gold bar with money falling", InputType.TEXT),
                ToolInputField("overlay_text", "Text Overlay (1-3 Words)", "e.g., I WON $1,000,000", InputType.TEXT)
            ),
            systemPrompt = "Deliver 3 thumbnail generation recipes with color theory, lighting contrast, text styling, and prompt generation.",
            userPromptTemplate = "Subject: {subject}\nOverlay: {overlay_text}"
        ),
        ToolDefinition(
            id = "studio_social_manager",
            name = "AI Social Media Manager",
            category = ToolCategory.STUDIOS,
            description = "End-to-end automated social management engine with multi-channel publishing scheduling and audience growth tactics.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("brand", "Brand Profile & Channels", "e.g., Aerovant AI, Instagram + LinkedIn + X", InputType.TEXT),
                ToolInputField("monthly_goal", "Primary Growth Goal", "e.g., Gain 5,000 target subscribers and drive 500 webinar signups", InputType.TEXT)
            ),
            systemPrompt = "Develop a comprehensive Social Media Management Blueprint covering Daily Content Batches, Community Engagement Rules, Influencer Outreach, and KPI Dashboards.",
            userPromptTemplate = "Brand: {brand}\nGoal: {monthly_goal}"
        ),
        ToolDefinition(
            id = "studio_website_builder",
            name = "AI Website Builder & Copy Studio",
            category = ToolCategory.STUDIOS,
            description = "Generate complete HTML/Tailwind wireframes, hero copy, feature sections, and conversion architecture.",
            creditCost = 8,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("business_name", "Business / Product Name", "e.g., Aerovant Cloud", InputType.TEXT),
                ToolInputField("product_value", "Core Value Proposition", "e.g., AI-powered super tools for modern digital creators and entrepreneurs", InputType.MULTILINE)
            ),
            systemPrompt = "Generate a full Landing Page Architecture: Navigation Bar, Hero Section (Headline, Subhead, CTA buttons), Social Proof, 3-Card Feature Grid, FAQ Section, and Footer.",
            userPromptTemplate = "Name: {business_name}\nValue: {product_value}"
        ),
        ToolDefinition(
            id = "studio_excel_analyst",
            name = "AI Excel & Data Analyst",
            category = ToolCategory.STUDIOS,
            description = "Formulate complex Excel/Sheets formulas, write automated Python/Pandas data transformations, and generate charts.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("task", "What calculation or formula do you need?", "e.g., Calculate 3-month moving average and highlight rows where churn exceeds 5%", InputType.MULTILINE)
            ),
            systemPrompt = "Provide the exact Excel/Google Sheets formula (e.g., INDEX/MATCH, XLOOKUP, QUERY, LAMBDA), explain step-by-step how it works, and provide sample data representation.",
            userPromptTemplate = "Data Task:\n{task}"
        ),
        ToolDefinition(
            id = "studio_logo_brand",
            name = "AI Logo & Brand Studio",
            category = ToolCategory.STUDIOS,
            description = "Design cohesive brand identities, color hex palettes, typography pairings, and vector logo prompts.",
            creditCost = 6,
            isStudioMedia = true,
            inputs = listOf(
                ToolInputField("brand_name", "Brand Name", "e.g., Aerovant", InputType.TEXT),
                ToolInputField("industry", "Industry & Vibe", "e.g., Futuristic AI intelligence, deep navy and cyan glowing aesthetic", InputType.TEXT)
            ),
            systemPrompt = "Build a complete Brand Identity Kit: 1. Logo Symbolism & Minimalist Vector Prompt; 2. 5-Color Semantic Hex Palette; 3. Typography Pairing; 4. Brand Personality Guidelines.",
            userPromptTemplate = "Brand: {brand_name}\nIndustry/Vibe: {industry}"
        ),
        ToolDefinition(
            id = "studio_character_creator",
            name = "AI Character Creator",
            category = ToolCategory.STUDIOS,
            description = "Flesh out rich fictional characters with backstory, physical appearance prompts, personality traits, and dialogue voice.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("concept", "Character Concept", "e.g., A rogue cybernetic pilot in a neon-lit futuristic megacity", InputType.TEXT)
            ),
            systemPrompt = "Create a multi-dimensional character profile: Name, Appearance Description (ready for AI image generation), Backstory, Flaws, Motivation, Catchphrase, and Sample Dialogue.",
            userPromptTemplate = "Concept: {concept}"
        ),
        ToolDefinition(
            id = "studio_animation",
            name = "AI Animation Studio",
            category = ToolCategory.STUDIOS,
            description = "Storyboard dynamic 2D/3D animation sequences with keyframe descriptions, easing directives, and audio timing.",
            creditCost = 7,
            isStudioMedia = true,
            inputs = listOf(
                ToolInputField("scene_idea", "Animation Scene Idea", "e.g., A seed sprouting into an incandescent tree of light in fast motion", InputType.TEXT)
            ),
            systemPrompt = "Deliver an animator's Keyframe Exposure Sheet: Frame 0 (Establish), Frame 30 (Anticipation), Frame 60 (Action Peak), Frame 90 (Follow-through), plus visual motion and FX notes.",
            userPromptTemplate = "Scene: {scene_idea}"
        ),
        ToolDefinition(
            id = "studio_ebook_creator",
            name = "AI Ebook Creator",
            category = ToolCategory.STUDIOS,
            description = "Generate comprehensive non-fiction or fiction book outlines, chapter drafts, and lead-magnet guides.",
            creditCost = 8,
            inputs = listOf(
                ToolInputField("book_topic", "Book Topic or Title", "e.g., The Autonomous Solopreneur: Building an AI-Driven Business", InputType.TEXT),
                ToolInputField("target_reader", "Target Reader", "e.g., Freelancers and agency owners wanting to scale", InputType.TEXT)
            ),
            systemPrompt = "Generate an exhaustive 8-Chapter Book Outline with Chapter Titles, Core Takeaways, Case Studies, and a fully drafted sample opening for Chapter 1.",
            userPromptTemplate = "Book Topic: {book_topic}\nTarget Reader: {target_reader}"
        ),
        ToolDefinition(
            id = "studio_meeting_assistant",
            name = "AI Meeting Assistant & Transcriber",
            category = ToolCategory.STUDIOS,
            description = "Convert messy meeting transcripts and audio notes into executive summaries, action items, and decision logs.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("transcript", "Paste Meeting Notes or Raw Transcript", "", InputType.MULTILINE)
            ),
            systemPrompt = "Analyze the meeting data and extract: 1. Executive Summary (100 words); 2. Key Decisions Made; 3. Action Items Table with Assignee & Deadline; 4. Unresolved Issues.",
            userPromptTemplate = "Meeting Content:\n{transcript}"
        ),
        ToolDefinition(
            id = "studio_resume_career",
            name = "AI Resume & Career Studio",
            category = ToolCategory.STUDIOS,
            description = "Craft ATS-compliant resume bullets with quantified impact metrics, cover letters, and interview coaching.",
            creditCost = 4,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("target_role", "Target Job Title", "e.g., Senior Android Engineer", InputType.TEXT),
                ToolInputField("experience", "Experience Highlights or Current Resume", "", InputType.MULTILINE)
            ),
            systemPrompt = "Transform the experience into high-impact ATS bullet points using Google's formula ('Accomplished [X] as measured by [Y] by doing [Z]'), plus 3 high-probability interview questions.",
            userPromptTemplate = "Role: {target_role}\nExperience:\n{experience}"
        ),
        ToolDefinition(
            id = "studio_infographic_maker",
            name = "AI Infographic Maker",
            category = ToolCategory.STUDIOS,
            description = "Transform complex data points into structured infographic blueprints with visual hierarchy and icon suggestions.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("topic", "Infographic Topic", "e.g., The Lifecycle of a Machine Learning Model", InputType.TEXT),
                ToolInputField("data_points", "Raw Facts or Steps", "", InputType.MULTILINE)
            ),
            systemPrompt = "Design a vertical infographic blueprint: Header/Banner, 4-Step Visual Flow with Icon recommendations, Key Stat Callout boxes, and Conclusion banner.",
            userPromptTemplate = "Topic: {topic}\nData:\n{data_points}"
        ),
        ToolDefinition(
            id = "studio_language_tutor",
            name = "AI Language Tutor Studio",
            category = ToolCategory.STUDIOS,
            description = "Comprehensive language curriculum builder with personalized flashcards, grammar rules, and cultural notes.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("target_lang", "Target Language", "e.g., Hindi, Urdu, Spanish, Mandarin, German", InputType.TEXT),
                ToolInputField("goal", "Learning Goal", "e.g., Business negotiations and formal email etiquette", InputType.TEXT)
            ),
            systemPrompt = "Create a structured lesson plan: 1. Core Vocabulary (10 words with phonetic spelling & usage); 2. Key Grammar Rule explained simply; 3. Roleplay Scenario; 4. Cultural Etiquette Tip.",
            userPromptTemplate = "Language: {target_lang}\nGoal: {goal}"
        ),
        ToolDefinition(
            id = "studio_workflow_automation",
            name = "AI Workflow Automation Studio",
            category = ToolCategory.STUDIOS,
            description = "Design Zapier/Make/n8n automation recipes and webhook payloads connecting your tools seamlessly.",
            creditCost = 6,
            inputs = listOf(
                ToolInputField("goal", "Automation Goal", "e.g., When a user submits a Typeform lead, enrich with Clearbit, add to HubSpot, and notify Slack", InputType.MULTILINE)
            ),
            systemPrompt = "Design an automated integration architecture: Trigger, Filters, Actions, JSON Payload mapping, Error Handling, and Test verification steps.",
            userPromptTemplate = "Goal:\n{goal}"
        ),
        ToolDefinition(
            id = "studio_cinematic_woman_video",
            name = "Cinematic Real Woman Video Studio",
            category = ToolCategory.STUDIOS,
            description = "Generate high-quality 1080p 30fps watermark-free MP4 cinematic videos featuring ultra-realistic real woman characters via 3-Scene Cinema AI, Gemini Pro, FLUX Realism, AI Horde, or HF Wan.",
            creditCost = 12,
            isFeatured = true,
            isStudioMedia = true,
            inputs = listOf(
                ToolInputField("character_role", "Character Role & Scene", "e.g., A confident young Indian woman in a tailored blazer walking through a modern glass terrace at golden hour", InputType.TEXT),
                ToolInputField("emotion", "Facial Expression & Motion", "e.g., Subtle natural smile, soft wind in hair, realistic blinking and calm eye contact", InputType.TEXT),
                ToolInputField(
                    "output_mode",
                    "Video Generation Engine",
                    "",
                    InputType.SELECT,
                    listOf(
                        "Real-Time 1080p MP4 (3-Scene Cinema AI)",
                        "Seedance 1.0 Cloud / 1080p Cinema MP4",
                        "Seedance Pro + Seedream 3-Scene 1080p MP4",
                        "Fast 1080p MP4 (Gemini Nano Banana Pro)",
                        "Free 1080p MP4 (FLUX Realism Cinema)",
                        "Free 1080p MP4 (FLUX 3D / Anime)",
                        "Free 1080p MP4 (AI Horde Unlimited)",
                        "Real MP4 Video (HF Wan 2.1/2.2)",
                        "Director Prompt Blueprint"
                    )
                ),
                ToolInputField("camera_lens", "Camera & Cinematic Style", "", InputType.SELECT, listOf("ARRI Alexa 65mm, 85mm f/1.4 lens, 8K Photorealistic", "RED Monstro V-Raptor, 50mm anamorphic, golden hour", "Sony FX9, 35mm cinematic prime, moody neon lighting"))
            ),
            systemPrompt = "Act as an award-winning Hollywood film director and master AI cinematographer. Output an ultra-detailed, photorealistic cinematic video generation prompt featuring a real woman character, including camera movement directives, hyper-realistic skin texture, volumetric ray-traced lighting, and emotional depth.",
            userPromptTemplate = "Scene/Role: {character_role}\nExpression: {emotion}\nCamera/Style: {camera_lens}\nGenerate the ultimate photorealistic cinematic video prompt."
        ),
        ToolDefinition(
            id = "studio_flux_realistic_image",
            name = "FLUX.1, Seedream & Free 4K Photo Studio",
            category = ToolCategory.STUDIOS,
            description = "Generate watermark-free DSLR-grade ultra-realistic portraits & 4K visuals via ByteDance Seedream/Pro, Gemini Nano Banana 2.1/Pro/Lite, Pollinations FLUX, AI Horde GPU, or HF FLUX.1.",
            creditCost = 5,
            isFeatured = true,
            isStudioMedia = true,
            inputs = listOf(
                ToolInputField("subject", "Photo Subject & Scene", "e.g., Portrait of a poised woman in evening couture standing in soft golden sunset light in Mumbai", InputType.MULTILINE),
                ToolInputField(
                    "flux_model",
                    "Free / Pro Engine",
                    "",
                    InputType.SELECT,
                    listOf(
                        "Gemini Nano Banana 2.1 (Free Ultra-HD)",
                        "ByteDance Seedream (Pollinations 4K)",
                        "ByteDance Seedream Pro (Pollinations)",
                        "Gemini 3 Pro Image (Studio Master)",
                        "Gemini Nano Banana Lite (Ultra-Fast)",
                        "Pollinations FLUX Realism (Free)",
                        "Pollinations FLUX 3D (Free CGI)",
                        "Pollinations FLUX Anime (Free)",
                        "Pollinations Turbo (Free Fast)",
                        "AI Horde (100% Free Unlimited)",
                        "black-forest-labs/FLUX.1-schnell",
                        "black-forest-labs/FLUX.1-dev"
                    )
                ),
                ToolInputField("lighting", "Camera & Lighting", "", InputType.SELECT, listOf("85mm f/1.4 Natural Golden Hour", "Studio Rembrandt Softbox", "Cinematic Neon Night Portrait", "Editorial Vogue Magazine Lighting"))
            ),
            systemPrompt = "Photorealistic photography synthesis using ByteDance Seedream, Gemini Nano Banana, Pollinations FLUX, AI Horde, or Hugging Face FLUX.1.",
            userPromptTemplate = "{subject}, {lighting}, ultra-realistic 8k photograph, natural skin pores, sharp focus, cinematic color grading, zero watermark"
        )
    ) + AdvancedStudioAITools.list

    val allTools: List<ToolDefinition> by lazy {
        socialMediaTools + businessTools + personalTools + youtubeTools + advancedAiTools + studioTools
    }

    fun getToolById(id: String): ToolDefinition? =
        allTools.firstOrNull { it.id.equals(id, ignoreCase = true) }

    fun getToolsByCategory(category: ToolCategory): List<ToolDefinition> =
        allTools.filter { it.category == category }

    fun searchTools(query: String): List<ToolDefinition> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return allTools
        return allTools.filter {
            it.name.lowercase().contains(trimmed) ||
            it.description.lowercase().contains(trimmed) ||
            it.category.displayName.lowercase().contains(trimmed)
        }
    }
}
