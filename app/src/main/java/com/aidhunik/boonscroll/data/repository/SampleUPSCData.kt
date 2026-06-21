package com.aidhunik.boonscroll.data.repository

import com.aidhunik.boonscroll.data.local.entity.CardEntity

object SampleUPSCData {

    private val allCards: List<CardEntity> = listOf(

        // ── HISTORY ──────────────────────────────────────────────────────────────
        CardEntity(10001, "UPSC", "History", "FACT",
            "When was the Battle of Plassey?",
            "1757 — Robert Clive defeated Siraj-ud-Daula, Nawab of Bengal. Mir Jafar betrayed the Nawab. First major British victory in India. Foundation of British rule in Bengal.",
            1, "sample"),
        CardEntity(10002, "UPSC", "History", "FACT",
            "What was the First War of Independence?",
            "1857 Sepoy Mutiny — started at Meerut on May 10, 1857. Bahadur Shah Zafar II declared emperor. Suppressed by British by 1858. Led to India going under direct Crown rule (end of East India Company).",
            2, "sample"),
        CardEntity(10003, "UPSC", "History", "FACT",
            "What was the Dandi March?",
            "March 12 – April 6, 1930. Gandhi walked 241 miles to Dandi beach to make salt. Defied British Salt Laws. Launched Civil Disobedience Movement. Marked by global media attention.",
            1, "sample"),
        CardEntity(10004, "UPSC", "History", "FACT",
            "What was the Non-Cooperation Movement?",
            "1920-1922 — Gandhi's first mass movement. Returned Kaisar-i-Hind medal. Boycott of British goods, courts, schools. Withdrawn after Chauri Chaura violence (Feb 1922) where 22 policemen killed.",
            2, "sample"),
        CardEntity(10005, "UPSC", "History", "NUMBER",
            "Key numbers: 1857 Revolt",
            "May 10, 1857 — Start at Meerut. 85 — Sepoys who refused greased cartridges at Barrackpore. 562 — Princely states integrated by Sardar Patel post-Independence. 1858 — Queen's Proclamation, direct Crown rule.",
            2, "sample"),
        CardEntity(10006, "UPSC", "History", "NUMBER",
            "Quit India Movement numbers",
            "Aug 8, 1942 — Resolution passed at Bombay. 'Do or Die' call by Gandhi. 60,000+ arrested including Gandhi, Nehru. 250+ railway stations, 500+ post offices damaged. Underground movement led by Aruna Asaf Ali.",
            2, "sample"),
        CardEntity(10007, "UPSC", "History", "MNEMONIC",
            "Remember causes of 1857 Revolt",
            "CADET: Cartridge controversy (greased with cow/pig fat), Annexation policy (Doctrine of Lapse), Discrimination (racial — Indians excluded from senior posts), Economy (drain of wealth), Taxes (heavy land revenue). Trigger: Enfield rifle cartridge.",
            3, "sample"),
        CardEntity(10008, "UPSC", "History", "MNEMONIC",
            "Remember Gandhian movements in order",
            "CHANCELLOR: Champaran (1917), Ahmedabad mill (1918), Kheda (1918), Non-Cooperation (1920), Civil Disobedience/Dandi (1930), Quit India (1942). Each escalated from local to national scale.",
            3, "sample"),

        // ── POLITY ──────────────────────────────────────────────────────────────
        CardEntity(10011, "UPSC", "Polity", "FACT",
            "What does Article 32 guarantee?",
            "Right to Constitutional Remedies — B.R. Ambedkar called it the 'heart and soul' of the Constitution. Allows citizens to approach Supreme Court directly for Fundamental Rights enforcement. Cannot be suspended except during Emergency (Art 359).",
            1, "sample"),
        CardEntity(10012, "UPSC", "Polity", "FACT",
            "What did the 42nd Amendment add?",
            "1976 amendment during Emergency under Indira Gandhi. Added 'Socialist', 'Secular', 'Integrity' to Preamble. Added Fundamental Duties (Part IVA). Curtailed judicial review. Called 'mini-Constitution'. Partially reversed by 44th Amendment (1978).",
            2, "sample"),
        CardEntity(10013, "UPSC", "Polity", "FACT",
            "What is the Doctrine of Basic Structure?",
            "Kesavananda Bharati case (1973). SC held Parliament cannot amend the 'basic structure' of the Constitution. Basic features: supremacy of Constitution, secular character, democratic republic, federalism, judicial review. Landmark limitation on amending power.",
            3, "sample"),
        CardEntity(10014, "UPSC", "Polity", "NUMBER",
            "Constitutional numbers you must know",
            "395 Articles, 12 Schedules, 22 Parts (original). Adopted: Nov 26, 1949. In force: Jan 26, 1950. Drafting: 2 years 11 months 18 days. Rajya Sabha: 250 seats (238 elected + 12 nominated). Lok Sabha: 543 elected + 2 nominated (Anglo-Indian, now removed by 104th Amendment).",
            2, "sample"),
        CardEntity(10015, "UPSC", "Polity", "NUMBER",
            "Writs — how many and which court",
            "5 writs: Habeas Corpus, Mandamus, Certiorari, Prohibition, Quo Warranto. Art 32 → Supreme Court (fundamental right itself). Art 226 → High Court (wider scope, even non-fundamental rights). HC can issue writs against private bodies too.",
            2, "sample"),
        CardEntity(10016, "UPSC", "Polity", "MNEMONIC",
            "Remember 5 writs with MCCHP",
            "MCCHP: Mandamus (command to do public duty), Certiorari (quash inferior court order), Corpus (Habeas Corpus — produce the body, personal liberty), Habeas = body in Latin, Prohibition (stop inferior court overstepping), Quo Warranto (challenge unlawful holding of office).",
            2, "sample"),
        CardEntity(10017, "UPSC", "Polity", "MNEMONIC",
            "Remember Directive Principles categories",
            "3 schools — Socialistic (equal pay, living wage, maternity relief), Gandhian (Panchayats, cottage industries, prohibition), Liberal-Intellectual (UCC, separation of judiciary). DPSP: Art 36–51. Not justiciable but fundamental to governance.",
            3, "sample"),

        // ── GEOGRAPHY ───────────────────────────────────────────────────────────
        CardEntity(10021, "UPSC", "Geography", "FACT",
            "Which states does the Tropic of Cancer pass through?",
            "8 states: Gujarat, Rajasthan, Madhya Pradesh, Chhattisgarh, Jharkhand, West Bengal, Tripura, Mizoram. Trick: 'Gujarat Roams Mainly Collecting Jewels While Travelling Miles' — G-R-M-C-J-W-T-M.",
            1, "sample"),
        CardEntity(10022, "UPSC", "Geography", "FACT",
            "What are the Western Ghats known for?",
            "UNESCO World Heritage Site (2012). Spans 6 states: Kerala, TN, Karnataka, Goa, Maharashtra, Gujarat. One of the 8 hottest biodiversity hotspots. Avg elevation 1,200m. Receives heavy SW monsoon rainfall. Origin of rivers: Godavari, Krishna, Kaveri.",
            2, "sample"),
        CardEntity(10023, "UPSC", "Geography", "FACT",
            "What is the significance of the Indo-Gangetic Plain?",
            "Most fertile and densely populated region. Formed by alluvial deposits of Indus, Ganga, Brahmaputra systems. Stretches 3,200 km. Breadth 150-300 km. Contains Punjab, Haryana, UP, Bihar, West Bengal. Breadbasket of India — wheat, rice, sugarcane.",
            1, "sample"),
        CardEntity(10024, "UPSC", "Geography", "NUMBER",
            "India's land borders — lengths",
            "Total land border: 15,200 km. Longest: Bangladesh 4,156 km. China: 3,488 km. Pakistan: 3,323 km. Nepal: 1,751 km. Myanmar: 1,643 km. Bhutan: 699 km. Afghanistan: 106 km. Coastline: 7,516 km (including island territories).",
            2, "sample"),
        CardEntity(10025, "UPSC", "Geography", "NUMBER",
            "Mountain peaks and river lengths",
            "Highest peak in India: Kangchenjunga (8,586m, Sikkim). Longest river: Ganga (2,525 km). Largest state by area: Rajasthan (342,239 sq km). Smallest state: Goa (3,702 sq km). Largest brackish water lake: Chilika Lake (Odisha). Highest lake: Gurudongmar (Sikkim, 5,430m).",
            3, "sample"),
        CardEntity(10026, "UPSC", "Geography", "MNEMONIC",
            "Remember Himalayan ranges West to East",
            "SHAPING: Siwalik (Sub-Himalayas), Himachal (Lesser Himalayas — Mussoorie, Shimla), Asam-Nepal (Great Himalayas — main range), Pirzantal Pass, Integrated passes. Or simply: SUB → LESSER → GREAT. Altitude increases northward. Trans-Himalayas (Ladakh, Karakoram) beyond.",
            3, "sample"),

        // ── ECONOMY ─────────────────────────────────────────────────────────────
        CardEntity(10031, "UPSC", "Economy", "FACT",
            "What was the Green Revolution?",
            "1960s–70s agricultural transformation. Led by M.S. Swaminathan (Father of Green Revolution in India). HYV seeds + fertilizers + irrigation. Wheat revolution in Punjab, Haryana, UP. Made India self-sufficient in food grains. But: groundwater depletion, soil degradation, regional inequality.",
            2, "sample"),
        CardEntity(10032, "UPSC", "Economy", "FACT",
            "What is NITI Aayog?",
            "National Institution for Transforming India. Replaced Planning Commission (Jan 1, 2015). PM is ex-officio Chairperson. Not a constitutional body — executive order. Key differences: bottom-up approach (vs top-down), states as equal partners, no fund allocation powers. Focus on policy design + advisory.",
            2, "sample"),
        CardEntity(10033, "UPSC", "Economy", "NUMBER",
            "GDP and economic indicators",
            "GDP (2024): ~$3.7 trillion nominal, $13.1 trillion PPP. 5th largest (nominal), 3rd largest (PPP). GDP growth: ~8.2% (FY24). Inflation target (RBI): 4% ± 2%. Repo rate: 6.5% (2024). Fiscal deficit target: 5.1% of GDP (FY25 BE). Tax-to-GDP ratio: ~11%.",
            3, "sample"),
        CardEntity(10034, "UPSC", "Economy", "NUMBER",
            "Five Year Plans — key facts",
            "12 Five Year Plans (1951–2017). 1st Plan: Agriculture focus, Damodar Valley. 2nd Plan (Nehru-Mahalanobis): Heavy industry. 5th Plan: Poverty eradication, Garibi Hatao. 8th Plan: Liberalization era. 12th Plan: Faster, sustainable, inclusive growth. Replaced by 3-year Action Plans under NITI Aayog.",
            2, "sample"),
        CardEntity(10035, "UPSC", "Economy", "MNEMONIC",
            "Remember types of unemployment",
            "FISSION: Frictional (between jobs), Institutional (laws/unions), Structural (skill mismatch), Seasonal (agriculture), Involuntary (willing but no jobs), Open (visible, counted), Natural Rate (frictional + structural). India's additional: Disguised unemployment (surplus labor in agriculture — marginal product = 0).",
            3, "sample"),

        // ── ART & CULTURE ────────────────────────────────────────────────────────
        CardEntity(10041, "UPSC", "Art & Culture", "FACT",
            "What are the four Vedas?",
            "Rigveda (hymns to gods, oldest ~1500 BCE), Samaveda (melodies/chants), Yajurveda (ritual formulas), Atharvaveda (magic/medicine, daily life). Composed in Vedic Sanskrit. Shruti (heard/revealed) texts. Passed down orally for thousands of years. UNESCO recognized Vedic chanting as Intangible Cultural Heritage.",
            1, "sample"),
        CardEntity(10042, "UPSC", "Art & Culture", "FACT",
            "What is the Ajanta Caves significance?",
            "30 rock-cut Buddhist cave monuments in Aurangabad, Maharashtra. 2nd century BCE to 6th century CE. UNESCO World Heritage Site (1983). Famous for Buddhist murals depicting Jataka tales. Rediscovered by British officer John Smith in 1819 during tiger hunt. Both viharas (monasteries) and chaityas (shrines).",
            2, "sample"),
        CardEntity(10043, "UPSC", "Art & Culture", "NUMBER",
            "Classical dance forms — how many",
            "8 classical dance forms recognized by Sangeet Natak Akademi: Bharatanatyam (TN), Kathak (UP/Rajasthan), Manipuri (Manipur), Odissi (Odisha), Kathakali (Kerala), Sattriya (Assam), Kuchipudi (AP), Mohiniyattam (Kerala). 9th: Chhau (recently included). Based on Natyashastra by Bharata Muni.",
            2, "sample"),
        CardEntity(10044, "UPSC", "Art & Culture", "MNEMONIC",
            "Remember classical dances — BK-MO-KSK-M",
            "BK-MO-KSK-M: Bharatanatyam (TN), Kathak (North), Manipuri, Odissi (Odisha), Kathakali (Kerala — elaborate makeup), Sattriya (Assam — Vaishnavite), Kuchipudi (AP — originated as dance drama), Mohiniyattam (Kerala — feminine grace). All have unique costumes and mudras.",
            2, "sample"),

        // ── ENVIRONMENT ──────────────────────────────────────────────────────────
        CardEntity(10051, "UPSC", "Environment", "FACT",
            "What is Project Tiger?",
            "Launched April 1, 1973 by PM Indira Gandhi. 53 Tiger Reserves (as of 2023). Managed by NTCA (National Tiger Conservation Authority). India's tiger population: 3,167 (2022 census) — 70% of world's wild tigers. Corbett Tiger Reserve was the first. Sariska and Panna were restocked after local extinction.",
            1, "sample"),
        CardEntity(10052, "UPSC", "Environment", "FACT",
            "What are Biodiversity Hotspots in India?",
            "4 biodiversity hotspots: Western Ghats + Sri Lanka, Himalayas (including parts of Nepal/China), Indo-Burma region (NE India), Sundaland (Andaman & Nicobar). Criteria: ≥1,500 endemic vascular plant species AND lost ≥70% of original habitat. India has 8.6% of world's biodiversity.",
            2, "sample"),
        CardEntity(10053, "UPSC", "Environment", "NUMBER",
            "India's forest cover facts",
            "Forest cover: 21.71% of India's total area (ISFR 2021). Target: 33% (National Forest Policy 1988). Very Dense Forest: 3.04%. Moderately Dense: 9.26%. Open Forest: 9.40%. MP has highest forest cover (77,073 sq km). Mizoram has highest % (84.53%). 2,261 sq km net increase in 2019-21.",
            2, "sample"),
        CardEntity(10054, "UPSC", "Environment", "MNEMONIC",
            "Remember wetlands — RAMSAR sites in India",
            "India has 75+ RAMSAR sites (most in Asia, as of 2023). Top states: UP (10), Gujarat (6). Remember famous ones: CHAT-KPW: Chilika (Odisha — largest), Harike (Punjab), Asthamudi (Kerala), Tsomoriri (Ladakh), Keoladeo Ghana (Rajasthan — birds), Point Calimere (TN), Wular (J&K).",
            3, "sample"),

        // ── SCIENCE & TECH ───────────────────────────────────────────────────────
        CardEntity(10061, "UPSC", "Science & Tech", "FACT",
            "What is Chandrayaan-3?",
            "India's third lunar mission. Launched: July 14, 2023. Landing: August 23, 2023 (South Pole — first ever). Vikram lander + Pragyan rover. Made India 4th country to land on Moon and 1st near South Pole. Detected sulfur, oxygen, iron on lunar surface. Mission cost: ₹615 crore ($75M).",
            1, "sample"),
        CardEntity(10062, "UPSC", "Science & Tech", "FACT",
            "What is India's Gaganyaan mission?",
            "India's first crewed spaceflight mission by ISRO. 3 Indian astronauts to Low Earth Orbit (400 km) for 3 days. Four astronauts selected (all IAF pilots, trained in Russia). Test Vehicle flights in 2023. Human mission targeted for 2025. Will make India 4th country with independent human spaceflight capability.",
            2, "sample"),
        CardEntity(10063, "UPSC", "Science & Tech", "NUMBER",
            "ISRO mission numbers",
            "Chandrayaan-1 (2008): Discovered water molecules on Moon. MOM/Mangalyaan (2014): ₹450 crore cost, reached Mars in first attempt. Aditya-L1 (2023): First solar mission, L1 Lagrange point. GSAT series: 20+ communication satellites. PSLV success rate: >95% (60+ launches). ISRO founded: August 15, 1969.",
            2, "sample"),
        CardEntity(10064, "UPSC", "Science & Tech", "MNEMONIC",
            "Remember nuclear power plants in India",
            "TNKTK-RK: Tarapur (Maharashtra, 1st), Narora (UP), Kakrapar (Gujarat), Rawatbhata (RAPS, Rajasthan), Kaiga (Karnataka), Kudankulam (TN, Russian collaboration — largest), Kalpakkam (TN — PFBR fast breeder). 22 nuclear reactors, 6,780 MW installed capacity.",
            3, "sample")
    )

    fun getCards(exam: String, topic: String, cardType: String): List<CardEntity> {
        val examUpper = exam.uppercase()
        val topicLower = topic.lowercase()
        return if (cardType == "RANDOM") {
            allCards.filter {
                it.exam.uppercase() == examUpper &&
                it.topic.lowercase() == topicLower
            }
        } else {
            allCards.filter {
                it.exam.uppercase() == examUpper &&
                it.topic.lowercase() == topicLower &&
                it.cardType == cardType
            }
        }
    }

    fun hasCards(exam: String, topic: String, cardType: String): Boolean =
        getCards(exam, topic, cardType).isNotEmpty()
}
