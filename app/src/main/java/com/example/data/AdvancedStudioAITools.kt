package com.example.data

import com.example.model.InputType
import com.example.model.ToolCategory
import com.example.model.ToolDefinition
import com.example.model.ToolInputField

object AdvancedStudioAITools {
    val list = listOf(
        ToolDefinition(
            id = "studio_ai_01",
            name = "Neural Cinematography & Shot Director",
            category = ToolCategory.STUDIOS,
            description = "Generate professional camera framing, lighting setups, focal lengths, and storyboard prompts for cinematic AI video generation.",
            creditCost = 5,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("scene", "Scene Description & Mood", "e.g., Cyberpunk detective walking in neon rain", InputType.TEXT),
                ToolInputField("camera", "Camera Movement", "", InputType.SELECT, listOf("FPV Drone Shot", "Cinematic Dolly Zoom", "Slow Pan & Tilt", "Handheld Action Cam", "Macro Close-up")),
                ToolInputField("lighting", "Lighting Style", "", InputType.SELECT, listOf("Blade Runner Neon", "Golden Hour Cinematic", "Moody Noir Shadows", "Studio Softbox", "Anamorphic Flares"))
            ),
            systemPrompt = "You are a Hollywood cinematography director. Provide exact camera parameters, lens mm, prompt engineering tags, and color grading instructions.",
            userPromptTemplate = "Scene: {scene}\nCamera: {camera}\nLighting: {lighting}"
        ),
        ToolDefinition(
            id = "studio_ai_02",
            name = "Generative 3D Asset & Texture Alchemist",
            category = ToolCategory.STUDIOS,
            description = "Design PBR material maps (Albedo, Normal, Roughness, Metalness) and 3D mesh prompts for game engines.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("material", "Material Description", "e.g., Weathered sci-fi titanium hull with scratches", InputType.TEXT),
                ToolInputField("style", "Art Style", "", InputType.SELECT, listOf("Photorealistic PBR", "Stylized Hand-Painted", "Cyberpunk Industrial", "Ancient Stone & Moss", "Low-Poly Retro"))
            ),
            systemPrompt = "You are a 3D technical artist. Generate comprehensive texture generation prompts and shader parameter sets.",
            userPromptTemplate = "Material: {material}\nStyle: {style}"
        ),
        ToolDefinition(
            id = "studio_ai_03",
            name = "AI Neural Style Transfer & Aesthetic Harmonizer",
            category = ToolCategory.STUDIOS,
            description = "Analyze reference master artworks and formulate precise style transfer prompts for digital branding.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("subject", "Subject Artwork", "e.g., Portrait of a futuristic astronaut", InputType.TEXT),
                ToolInputField("master_style", "Master Art Style / Artist", "e.g., H.R. Giger meets Studio Ghibli", InputType.TEXT)
            ),
            systemPrompt = "You are an expert digital art director. Synthesize style transfer parameters and neural render prompts.",
            userPromptTemplate = "Subject: {subject}\nMaster Style: {master_style}"
        ),
        ToolDefinition(
            id = "studio_ai_04",
            name = "AI Cinematic Trailer & Teaser Scriptwriter",
            category = ToolCategory.STUDIOS,
            description = "Write high-impact 60-second game or movie trailer scripts complete with sound design cues.",
            creditCost = 5,
            isFeatured = true,
            inputs = listOf(
                ToolInputField("title", "Project Title & Genre", "e.g., Chronos Odyssey - Sci-Fi Thriller", InputType.TEXT),
                ToolInputField("hook", "Core Premise / Hook", "e.g., Time stops every midnight for 60 seconds", InputType.TEXT),
                ToolInputField("pace", "Trailer Pacing", "", InputType.SELECT, listOf("Fast & Aggressive Beats", "Eerie & Atmospheric", "Emotional & Epic Build", "Teaser Mystery"))
            ),
            systemPrompt = "You are a senior trailer editor and Hollywood copywriter. Write a beat-by-beat 60s trailer script with visual and audio cues.",
            userPromptTemplate = "Title: {title}\nHook: {hook}\nPacing: {pace}"
        ),
        ToolDefinition(
            id = "studio_ai_05",
            name = "AI Audio Mastering & Stem Separation Coach",
            category = ToolCategory.STUDIOS,
            description = "Optimize EQ curves, compression ratios, and frequency balancing for broadcast-ready music and podcasts.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("track_type", "Audio Content Type", "", InputType.SELECT, listOf("Vocal Podcast", "EDM Track", "Cinematic Orchestral", "Rock Band Mix", "Lo-Fi Beats")),
                ToolInputField("issue", "Primary Audio Issue", "e.g., Muddy low-mids and harsh sibilance", InputType.TEXT)
            ),
            systemPrompt = "You are a Grammy-winning mastering engineer. Provide precise frequency EQ, multiband compression, and limiter settings.",
            userPromptTemplate = "Track Type: {track_type}\nIssue: {issue}"
        ),
        ToolDefinition(
            id = "studio_ai_06",
            name = "AI Generative UI/UX Design System Architect",
            category = ToolCategory.STUDIOS,
            description = "Create cohesive design systems, color palettes, typography scales, and component tokens for mobile apps.",
            creditCost = 5,
            inputs = listOf(
                ToolInputField("app_vibe", "App Vibe & Purpose", "e.g., Luxury fintech dark mode crypto wallet", InputType.TEXT),
                ToolInputField("platform", "Primary Platform", "", InputType.SELECT, listOf("Android Jetpack Compose", "iOS SwiftUI", "Cross-Platform Flutter", "Web SaaS Dashboard"))
            ),
            systemPrompt = "You are a Principal Design Systems Architect. Define M3 color tokens, typography scales, elevation curves, and layout spacing rules.",
            userPromptTemplate = "Vibe: {app_vibe}\nPlatform: {platform}"
        ),
        ToolDefinition(
            id = "studio_ai_07",
            name = "AI Comic Book & Graphic Novel Storyboarder",
            category = ToolCategory.STUDIOS,
            description = "Break down script chapters into panel layouts, speech bubble placements, and dynamic action angles.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("script", "Scene Script Segment", "e.g., Hero discovers secret underground alien mech hangar", InputType.MULTILINE),
                ToolInputField("art_style", "Comic Art Style", "", InputType.SELECT, listOf("Cyberpunk Manga", "American Noir Ink", "Vibrant Webtoon", "Vintage Golden Age"))
            ),
            systemPrompt = "You are a veteran comic book artist and writer. Detail page panel grids, camera angles, and dialogue balloon placement.",
            userPromptTemplate = "Script: {script}\nStyle: {art_style}"
        ),
        ToolDefinition(
            id = "studio_ai_08",
            name = "AI Virtual Fashion & Apparel Lookbook Generator",
            category = ToolCategory.STUDIOS,
            description = "Design virtual streetwear and couture fashion collections with hyper-realistic fabric texture prompts.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("collection", "Collection Theme", "e.g., Neo-Tokyo Cyberpunk Streetwear 2027", InputType.TEXT),
                ToolInputField("garment", "Featured Garment", "", InputType.SELECT, listOf("Oversized Techwear Parka", "Holographic Bomber Jacket", "Modular Utility Vest", "Avant-Garde Knitwear"))
            ),
            systemPrompt = "You are a high-fashion creative director. Provide detailed apparel construction notes and generative rendering prompts.",
            userPromptTemplate = "Collection: {collection}\nGarment: {garment}"
        ),
        ToolDefinition(
            id = "studio_ai_09",
            name = "AI Ambient Soundscape & Foley Generator Prompt Studio",
            category = ToolCategory.STUDIOS,
            description = "Craft intricate audio generation prompts for immersive cinematic soundscapes, atmospheres, and foley effects.",
            creditCost = 3,
            inputs = listOf(
                ToolInputField("environment", "Environment Setting", "e.g., Abandoned space station corridors with dripping water", InputType.TEXT),
                ToolInputField("mood", "Emotional Atmosphere", "", InputType.SELECT, listOf("Tense & Suspenseful", "Serene & Meditative", "Dystopian Industrial", "Eerie & Mysterious"))
            ),
            systemPrompt = "You are a lead sound designer for blockbuster video games. Create detailed audio synthesis prompts.",
            userPromptTemplate = "Environment: {environment}\nMood: {mood}"
        ),
        ToolDefinition(
            id = "studio_ai_10",
            name = "AI Podcast Episode Show Notes & Chapter Marker AI",
            category = ToolCategory.STUDIOS,
            description = "Transform raw podcast transcriptions into structured show notes, timestamps, quotes, and newsletter blurbs.",
            creditCost = 4,
            inputs = listOf(
                ToolInputField("transcript", "Transcript Summary / Topic", "e.g., Interview with AI researcher on AGI safety", InputType.MULTILINE),
                ToolInputField("host", "Podcast Name", "e.g., The Future Pulse", InputType.TEXT)
            ),
            systemPrompt = "You are a professional podcast producer. Generate catchy titles, bulleted takeaways, time-coded chapter markers, and social clips.",
            userPromptTemplate = "Podcast: {host}\nContent: {transcript}"
        ),
        ToolDefinition(id = "studio_ai_11", name = "AI Architectural Interior Lighting Designer", category = ToolCategory.STUDIOS, description = "Design architectural lighting layouts and mood boards for modern residential spaces.", creditCost = 4, inputs = listOf(ToolInputField("room", "Room Type", "", InputType.TEXT), ToolInputField("style", "Interior Style", "", InputType.TEXT)), systemPrompt = "Design lighting layout.", userPromptTemplate = "{room} | {style}"),
        ToolDefinition(id = "studio_ai_12", name = "AI Character Concept Art Sheet Generator", category = ToolCategory.STUDIOS, description = "Create character turnaround sheets with facial expressions and weapon loadouts.", creditCost = 5, inputs = listOf(ToolInputField("character", "Character Concept", "", InputType.TEXT), ToolInputField("genre", "Genre", "", InputType.TEXT)), systemPrompt = "Design character sheet.", userPromptTemplate = "{character} | {genre}"),
        ToolDefinition(id = "studio_ai_13", name = "AI Video Color Grading LUT & Mood Designer", category = ToolCategory.STUDIOS, description = "Formulate custom color grading looks and curve adjustments for cinematic video.", creditCost = 4, inputs = listOf(ToolInputField("vibe", "Desired Vibe", "", InputType.TEXT), ToolInputField("camera", "Camera Profile", "", InputType.TEXT)), systemPrompt = "Formulate color grade.", userPromptTemplate = "{vibe} | {camera}"),
        ToolDefinition(id = "studio_ai_14", name = "AI Lyricist & Melody Hook Crafter", category = ToolCategory.STUDIOS, description = "Write catchy song lyrics and melodic hook structures across pop, rock, and hip-hop.", creditCost = 4, inputs = listOf(ToolInputField("genre", "Music Genre", "", InputType.TEXT), ToolInputField("theme", "Lyrical Theme", "", InputType.TEXT)), systemPrompt = "Write song lyrics.", userPromptTemplate = "{genre} | {theme}"),
        ToolDefinition(id = "studio_ai_15", name = "AI AR Filter & Lens Effect Concept Architect", category = ToolCategory.STUDIOS, description = "Design augmented reality face and world effects for Instagram and TikTok.", creditCost = 4, inputs = listOf(ToolInputField("filter_type", "Filter Type", "", InputType.TEXT), ToolInputField("theme", "Theme", "", InputType.TEXT)), systemPrompt = "Design AR effect.", userPromptTemplate = "{filter_type} | {theme}"),
        ToolDefinition(id = "studio_ai_16", name = "AI Typography & Custom Logo Mark Generator", category = ToolCategory.STUDIOS, description = "Brainstorm vector monogram concepts and custom lettering logomarks.", creditCost = 4, inputs = listOf(ToolInputField("brand", "Brand Name", "", InputType.TEXT), ToolInputField("aesthetic", "Aesthetic", "", InputType.TEXT)), systemPrompt = "Design logo concept.", userPromptTemplate = "{brand} | {aesthetic}"),
        ToolDefinition(id = "studio_ai_17", name = "AI Stop-Motion & Claymation Prompt Crafter", category = ToolCategory.STUDIOS, description = "Generate specialized claymation and stop-motion style prompts for AI video generators.", creditCost = 3, inputs = listOf(ToolInputField("character", "Character", "", InputType.TEXT), ToolInputField("action", "Action", "", InputType.TEXT)), systemPrompt = "Craft stop-motion prompt.", userPromptTemplate = "{character} | {action}"),
        ToolDefinition(id = "studio_ai_18", name = "AI Product Packaging & 3D Mockup Director", category = ToolCategory.STUDIOS, description = "Design sustainable and eye-catching retail packaging mockups with die-cut layouts.", creditCost = 4, inputs = listOf(ToolInputField("product", "Product", "", InputType.TEXT), ToolInputField("material", "Packaging Material", "", InputType.TEXT)), systemPrompt = "Design packaging mockup.", userPromptTemplate = "{product} | {material}"),
        ToolDefinition(id = "studio_ai_19", name = "AI Virtual Influencer & Persona Content Creator", category = ToolCategory.STUDIOS, description = "Develop backstories, visual aesthetics, and content pillars for virtual AI influencers.", creditCost = 4, inputs = listOf(ToolInputField("persona_name", "Influencer Name", "", InputType.TEXT), ToolInputField("niche", "Niche", "", InputType.TEXT)), systemPrompt = "Develop virtual influencer.", userPromptTemplate = "{persona_name} | {niche}"),
        ToolDefinition(id = "studio_ai_20", name = "AI Isometric World & Level Design Architect", category = ToolCategory.STUDIOS, description = "Design detailed isometric diorama concepts for indie video games and NFT worlds.", creditCost = 4, inputs = listOf(ToolInputField("setting", "World Setting", "", InputType.TEXT), ToolInputField("style", "Art Style", "", InputType.TEXT)), systemPrompt = "Design isometric world.", userPromptTemplate = "{setting} | {style}"),
        ToolDefinition(id = "studio_ai_21", name = "AI Explainer Video Storyboard & Voiceover Script", category = ToolCategory.STUDIOS, description = "Write engaging 90-second animated SaaS explainer video scripts with visual prompts.", creditCost = 4, inputs = listOf(ToolInputField("product", "SaaS Product", "", InputType.TEXT), ToolInputField("audience", "Target Audience", "", InputType.TEXT)), systemPrompt = "Write explainer video script.", userPromptTemplate = "{product} | {audience}"),
        ToolDefinition(id = "studio_ai_22", name = "AI Generative Art Generator Prompt Studio", category = ToolCategory.STUDIOS, description = "Formulate mathematical and algorithmic generative art prompts (Processing, TouchDesigner).", creditCost = 3, inputs = listOf(ToolInputField("algorithm", "Algorithm / Style", "", InputType.TEXT), ToolInputField("palette", "Color Palette", "", InputType.TEXT)), systemPrompt = "Craft generative art prompt.", userPromptTemplate = "{algorithm} | {palette}"),
        ToolDefinition(id = "studio_ai_23", name = "AI Museum Exhibition & Gallery Curator", category = ToolCategory.STUDIOS, description = "Design immersive digital art gallery layouts and visitor curation themes.", creditCost = 4, inputs = listOf(ToolInputField("exhibition_theme", "Exhibition Theme", "", InputType.TEXT), ToolInputField("medium", "Art Medium", "", InputType.TEXT)), systemPrompt = "Curate exhibition layout.", userPromptTemplate = "{exhibition_theme} | {medium}"),
        ToolDefinition(id = "studio_ai_24", name = "AI Book Cover & Typography Master", category = ToolCategory.STUDIOS, description = "Design striking bestselling book cover layouts, spine typography, and blurb hooks.", creditCost = 4, inputs = listOf(ToolInputField("book_title", "Book Title", "", InputType.TEXT), ToolInputField("genre", "Genre", "", InputType.TEXT)), systemPrompt = "Design book cover.", userPromptTemplate = "{book_title} | {genre}"),
        ToolDefinition(id = "studio_ai_25", name = "AI Video Game Quest & Lore Designer", category = ToolCategory.STUDIOS, description = "Write branching RPG quest lines, NPC backstories, and faction lore.", creditCost = 4, inputs = listOf(ToolInputField("game_setting", "Game Setting", "", InputType.TEXT), ToolInputField("quest_type", "Quest Type", "", InputType.TEXT)), systemPrompt = "Design RPG quest.", userPromptTemplate = "{game_setting} | {quest_type}"),
        ToolDefinition(id = "studio_ai_26", name = "AI ASMR & Relaxing Audio Trigger Scriptwriter", category = ToolCategory.STUDIOS, description = "Write tingling ASMR trigger scripts with specific stereo panning and whisper cues.", creditCost = 3, inputs = listOf(ToolInputField("trigger", "ASMR Trigger", "", InputType.TEXT), ToolInputField("vibe", "Vibe", "", InputType.TEXT)), systemPrompt = "Write ASMR script.", userPromptTemplate = "{trigger} | {vibe}"),
        ToolDefinition(id = "studio_ai_27", name = "AI Tattoo Flash & Body Art Designer", category = ToolCategory.STUDIOS, description = "Generate intricate tattoo flash sheet concepts (Neo-Traditional, Cyber-Sigilism, Japanese).", creditCost = 4, inputs = listOf(ToolInputField("motif", "Main Motif / Subject", "", InputType.TEXT), ToolInputField("tattoo_style", "Tattoo Style", "", InputType.TEXT)), systemPrompt = "Design tattoo flash.", userPromptTemplate = "{motif} | {tattoo_style}"),
        ToolDefinition(id = "studio_ai_28", name = "AI Mood Board & Brand Aesthetic Curator", category = ToolCategory.STUDIOS, description = "Synthesize visual mood boards with hex color harmonies and texture textures.", creditCost = 3, inputs = listOf(ToolInputField("brand_essence", "Brand Essence", "", InputType.TEXT), ToolInputField("target_audience", "Target Audience", "", InputType.TEXT)), systemPrompt = "Curate brand mood board.", userPromptTemplate = "{brand_essence} | {target_audience}"),
        ToolDefinition(id = "studio_ai_29", name = "AI Board Game & Card Game Rulebook Architect", category = ToolCategory.STUDIOS, description = "Design mechanics, card effects, and rulebook clarity for tabletop indie games.", creditCost = 4, inputs = listOf(ToolInputField("game_concept", "Game Concept", "", InputType.TEXT), ToolInputField("player_count", "Player Count", "", InputType.TEXT)), systemPrompt = "Design board game mechanics.", userPromptTemplate = "{game_concept} | {player_count}"),
        ToolDefinition(id = "studio_ai_30", name = "AI Sci-Fi Prop & Weapon Blueprint Designer", category = ToolCategory.STUDIOS, description = "Draft technical blueprints and lore descriptions for futuristic sci-fi props and weaponry.", creditCost = 4, inputs = listOf(ToolInputField("prop_type", "Prop Type", "", InputType.TEXT), ToolInputField("tech_level", "Tech Level", "", InputType.TEXT)), systemPrompt = "Design sci-fi prop blueprint.", userPromptTemplate = "{prop_type} | {tech_level}"),
        ToolDefinition(id = "studio_ai_31", name = "AI Photorealistic Food Styling & Menu Director", category = ToolCategory.STUDIOS, description = "Design mouthwatering culinary plating guides and restaurant menu photography prompts.", creditCost = 3, inputs = listOf(ToolInputField("dish", "Dish Description", "", InputType.TEXT), ToolInputField("cuisine", "Cuisine Style", "", InputType.TEXT)), systemPrompt = "Design food styling prompt.", userPromptTemplate = "{dish} | {cuisine}"),
        ToolDefinition(id = "studio_ai_32", name = "AI Virtual Concert Stage & Lighting Visualizer", category = ToolCategory.STUDIOS, description = "Design massive festival stage designs, laser arrays, and LED wall visuals.", creditCost = 5, inputs = listOf(ToolInputField("artist_vibe", "Artist Vibe & Genre", "", InputType.TEXT), ToolInputField("venue", "Venue Scale", "", InputType.TEXT)), systemPrompt = "Design virtual stage setup.", userPromptTemplate = "{artist_vibe} | {venue}"),
        ToolDefinition(id = "studio_ai_33", name = "AI Architectural Exterior Facade & Landscaping", category = ToolCategory.STUDIOS, description = "Design striking modern architectural facades and sustainable landscaping layouts.", creditCost = 4, inputs = listOf(ToolInputField("building_type", "Building Type", "", InputType.TEXT), ToolInputField("architectural_style", "Style", "", InputType.TEXT)), systemPrompt = "Design architectural facade.", userPromptTemplate = "{building_type} | {architectural_style}"),
        ToolDefinition(id = "studio_ai_34", name = "AI Custom Icon Pack & Glyph System Designer", category = ToolCategory.STUDIOS, description = "Design consistent vector icon sets with unified stroke weights and corner radii.", creditCost = 4, inputs = listOf(ToolInputField("theme", "Icon Pack Theme", "", InputType.TEXT), ToolInputField("style", "Visual Style", "", InputType.TEXT)), systemPrompt = "Design icon pack specs.", userPromptTemplate = "{theme} | {style}"),
        ToolDefinition(id = "studio_ai_35", name = "AI Stand-Up Comedy & Monologue Scriptwriter", category = ToolCategory.STUDIOS, description = "Write witty stand-up comedy sets and dramatic stage monologues.", creditCost = 4, inputs = listOf(ToolInputField("topic", "Comedy Topic / Premise", "", InputType.TEXT), ToolInputField("persona", "Comedian Persona", "", InputType.TEXT)), systemPrompt = "Write stand-up set.", userPromptTemplate = "{topic} | {persona}"),
        ToolDefinition(id = "studio_ai_36", name = "AI Event Stage Backdrop & Banner Designer", category = ToolCategory.STUDIOS, description = "Design professional conference stage banners, step-and-repeat walls, and podium branding.", creditCost = 3, inputs = listOf(ToolInputField("event", "Event Name & Theme", "", InputType.TEXT), ToolInputField("sponsor_logos", "Sponsor Count", "", InputType.TEXT)), systemPrompt = "Design event backdrop.", userPromptTemplate = "{event} | {sponsor_logos}"),
        ToolDefinition(id = "studio_ai_37", name = "AI Retro Pixel Art & 16-Bit Sprite Creator", category = ToolCategory.STUDIOS, description = "Formulate precise pixel art prompts for retro RPG characters, items, and tilesets.", creditCost = 3, inputs = listOf(ToolInputField("sprite", "Sprite Subject", "", InputType.TEXT), ToolInputField("era", "Pixel Era", "", InputType.SELECT, listOf("8-Bit NES", "16-Bit SNES", "GameBoy Monochrome", "Cyberpunk Neo-Pixel"))), systemPrompt = "Craft pixel art prompt.", userPromptTemplate = "{sprite} | {era}"),
        ToolDefinition(id = "studio_ai_38", name = "AI Vinyl Record & Album Art Director", category = ToolCategory.STUDIOS, description = "Design striking gatefold vinyl packaging and album art concepts.", creditCost = 4, inputs = listOf(ToolInputField("album_title", "Album Title", "", InputType.TEXT), ToolInputField("music_genre", "Music Genre", "", InputType.TEXT)), systemPrompt = "Design album art.", userPromptTemplate = "{album_title} | {music_genre}"),
        ToolDefinition(id = "studio_ai_39", name = "AI Surrealist Dreamscape & Abstract Visualizer", category = ToolCategory.STUDIOS, description = "Craft mind-bending surrealist art prompts inspired by Dalí, Escher, and Magritte.", creditCost = 4, inputs = listOf(ToolInputField("concept", "Dream Concept", "", InputType.TEXT), ToolInputField("surreal_element", "Key Surreal Element", "", InputType.TEXT)), systemPrompt = "Craft surrealist prompt.", userPromptTemplate = "{concept} | {surreal_element}"),
        ToolDefinition(id = "studio_ai_40", name = "AI YouTube Thumbnail Composition & Psychology Coach", category = ToolCategory.STUDIOS, description = "Design high-CTR YouTube thumbnail compositions, facial expressions, and text overlays.", creditCost = 4, inputs = listOf(ToolInputField("video_title", "Video Title", "", InputType.TEXT), ToolInputField("niche", "Channel Niche", "", InputType.TEXT)), systemPrompt = "Coach thumbnail design.", userPromptTemplate = "{video_title} | {niche}"),
        ToolDefinition(id = "studio_ai_41", name = "AI Origami & Papercraft 3D Sculpture Designer", category = ToolCategory.STUDIOS, description = "Design intricate papercraft and low-poly geometric sculpture prompts.", creditCost = 3, inputs = listOf(ToolInputField("subject", "Sculpture Subject", "", InputType.TEXT), ToolInputField("material_texture", "Paper Texture", "", InputType.TEXT)), systemPrompt = "Design papercraft prompt.", userPromptTemplate = "{subject} | {material_texture}"),
        ToolDefinition(id = "studio_ai_42", name = "AI Stained Glass & Mosaic Art Director", category = ToolCategory.STUDIOS, description = "Design gothic cathedral stained glass window and modern mosaic art prompts.", creditCost = 3, inputs = listOf(ToolInputField("scene", "Scene Subject", "", InputType.TEXT), ToolInputField("style", "Stained Glass Style", "", InputType.TEXT)), systemPrompt = "Design stained glass prompt.", userPromptTemplate = "{scene} | {style}"),
        ToolDefinition(id = "studio_ai_43", name = "AI Neon Sign & Cyberpunk Alleyway Designer", category = ToolCategory.STUDIOS, description = "Design glowing neon sign typography and atmospheric cyberpunk street lighting.", creditCost = 3, inputs = listOf(ToolInputField("text_or_symbol", "Sign Text / Symbol", "", InputType.TEXT), ToolInputField("alley_vibe", "Alley Vibe", "", InputType.TEXT)), systemPrompt = "Design neon sign prompt.", userPromptTemplate = "{text_or_symbol} | {alley_vibe}"),
        ToolDefinition(id = "studio_ai_44", name = "AI Botanical & Floral Arrangement Stylist", category = ToolCategory.STUDIOS, description = "Design elegant wedding floral centerpieces and botanical greenhouse layouts.", creditCost = 3, inputs = listOf(ToolInputField("occasion", "Occasion", "", InputType.TEXT), ToolInputField("color_palette", "Color Palette", "", InputType.TEXT)), systemPrompt = "Design floral arrangement.", userPromptTemplate = "{occasion} | {color_palette}"),
        ToolDefinition(id = "studio_ai_45", name = "AI Aquatic & Deep Sea Ecosystem Worldbuilder", category = ToolCategory.STUDIOS, description = "Design bioluminescent deep-sea creatures and underwater coral cityscapes.", creditCost = 4, inputs = listOf(ToolInputField("creature_or_setting", "Creature / Setting", "", InputType.TEXT), ToolInputField("depth", "Ocean Depth", "", InputType.TEXT)), systemPrompt = "Design aquatic world.", userPromptTemplate = "{creature_or_setting} | {depth}"),
        ToolDefinition(id = "studio_ai_46", name = "AI Celestial & Astronomy Observatory Concept Artist", category = ToolCategory.STUDIOS, description = "Design deep space nebulae, exoplanet surfaces, and futuristic space observatories.", creditCost = 4, inputs = listOf(ToolInputField("celestial_body", "Celestial Object", "", InputType.TEXT), ToolInputField("mood", "Mood", "", InputType.TEXT)), systemPrompt = "Design celestial art.", userPromptTemplate = "{celestial_body} | {mood}"),
        ToolDefinition(id = "studio_ai_47", name = "AI Steampunk & Victorian Clockwork Mechanism Designer", category = ToolCategory.STUDIOS, description = "Design intricate brass gear assemblies, airships, and Victorian clockwork automatons.", creditCost = 4, inputs = listOf(ToolInputField("mechanism", "Mechanism / Device", "", InputType.TEXT), ToolInputField("material", "Materials (Brass, Copper)", "", InputType.TEXT)), systemPrompt = "Design steampunk mechanism.", userPromptTemplate = "{mechanism} | {material}"),
        ToolDefinition(id = "studio_ai_48", name = "AI Minimalist Zen Garden & Japanese Architecture", category = ToolCategory.STUDIOS, description = "Design tranquil minimalist Zen rock gardens, shoji screen interiors, and temples.", creditCost = 3, inputs = listOf(ToolInputField("element", "Garden Element", "", InputType.TEXT), ToolInputField("season", "Season", "", InputType.TEXT)), systemPrompt = "Design Zen garden.", userPromptTemplate = "{element} | {season}"),
        ToolDefinition(id = "studio_ai_49", name = "AI Holographic UI & Sci-Fi HUD Experience Designer", category = ToolCategory.STUDIOS, description = "Design futuristic translucent holographic heads-up displays and spaceship interfaces.", creditCost = 4, inputs = listOf(ToolInputField("hud_system", "HUD System Purpose", "", InputType.TEXT), ToolInputField("color_glow", "Glow Color", "", InputType.TEXT)), systemPrompt = "Design holographic HUD.", userPromptTemplate = "{hud_system} | {color_glow}"),
        ToolDefinition(id = "studio_ai_50", name = "AI Epic Fantasy Castle & Citadel Worldbuilder", category = ToolCategory.STUDIOS, description = "Design towering fantasy fortresses, dragon roosts, and medieval citadel bastions.", creditCost = 4, inputs = listOf(ToolInputField("citadel_name", "Citadel Name & Vibe", "", InputType.TEXT), ToolInputField("terrain", "Surrounding Terrain", "", InputType.TEXT)), systemPrompt = "Design fantasy citadel.", userPromptTemplate = "{citadel_name} | {terrain}")
    )
}
