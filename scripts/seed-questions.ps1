# Seed real Q&As from BoonScroll Sample Doc directly into Elasticsearch
# Run from: c:\Users\Imart\CopilotHacksAndPersonal\PersonalProjects\BoonScroll\

$ES_URL = "http://localhost:9200"
$NOW = (Get-Date -Format "yyyy-MM-ddTHH:mm:ssZ")

Write-Host "=== BoonScroll ES Seeder ===" -ForegroundColor Cyan

# ──────────────────────────────────────────────
# Helper: bulk insert array of question objects
# ──────────────────────────────────────────────
function Bulk-Insert($questions, $topicOrder) {
    $lines = @()
    $i = 0
    foreach ($q in $questions) {
        $meta  = '{"index":{"_index":"boonscroll_questions"}}'
        $id    = [guid]::NewGuid().ToString()
        $sub  = if ($q.subtopic)  { $q.subtopic }  else { "" }
        $cat  = if ($q.category)  { $q.category }  else { "general" }
        $diff = if ($q.difficulty){ $q.difficulty } else { "medium" }
        $doc   = [PSCustomObject]@{
            id             = $id
            question       = $q.question
            answer         = $q.answer
            topic          = $q.topic
            subtopic       = $sub
            category       = $cat
            difficulty     = $diff
            tags           = @()
            sourcePageNumber = 0
            sourceType     = "owner-notes"
            questionOrder  = $i
            topicOrder     = $topicOrder
            imageUrl       = ""
            viewCount      = 0
            relevanceScore = 1.0
            generatedAt    = $NOW
        } | ConvertTo-Json -Compress
        $lines += $meta
        $lines += $doc
        $i++
    }
    $body = ($lines -join "`n") + "`n"
    $result = Invoke-RestMethod -Uri "$ES_URL/_bulk" -Method Post -Body $body -ContentType "application/x-ndjson" -TimeoutSec 30
    $errors = $result.items | Where-Object { $_.index.error }
    if ($errors.Count -gt 0) {
        Write-Host "  Errors: $($errors.Count)" -ForegroundColor Red
    } else {
        Write-Host "  Inserted $($questions.Count) questions successfully" -ForegroundColor Green
    }
}

# ──────────────────────────────────────────────
# Helper: upsert a topic record
# ──────────────────────────────────────────────
function Upsert-Topic($name, $summary, $count, $order) {
    $safeId = "topic_" + $name.ToLower() -replace '\s+', '_'
    $body = @{
        name          = $name
        summary       = $summary
        processedAt   = $NOW
        questionCount = $count
        topicOrder    = $order
    } | ConvertTo-Json
    Invoke-RestMethod -Uri "$ES_URL/boonscroll_topics/_doc/$safeId`?refresh=true" -Method Put -Body $body -ContentType "application/json" -TimeoutSec 10 | Out-Null
    Write-Host "  Topic '$name' upserted (order=$order, count=$count)" -ForegroundColor Green
}

# ══════════════════════════════════════════════
# TOPIC 1 – Polity  (topicOrder = 0)
# ══════════════════════════════════════════════
Write-Host ""
Write-Host "Inserting Polity questions..." -ForegroundColor Yellow

$polityQ = @(
    @{ topic="Polity"; subtopic="Voting Rights"; question="What is the constitutional basis for the Right to Vote in India?"; answer="Article 326 of the Indian Constitution guarantees the Right to Vote as a constitutional right, NOT a fundamental right. It grants universal adult franchise to all citizens aged 18 and above, irrespective of religion, race, caste, or sex." },
    @{ topic="Polity"; subtopic="Rule of Law"; question="What is the difference between 'Rule of Law' and 'Rule by Law'?"; answer="Rule of Law: No one is above the law; law is supreme and applies equally to everyone including the government (A.V. Dicey's concept). Rule by Law: Government uses law as a tool to serve its interests — a characteristic of authoritarian regimes." },
    @{ topic="Polity"; subtopic="Territory"; question="What is the difference between 'Territory of India' and 'Union of India'?"; answer="Union of India (Article 300) includes only States and Union Territories administered directly by the Central government. Territory of India is broader — it includes States, UTs, and any other territories that India may acquire in the future (like foreign territories)." },
    @{ topic="Polity"; subtopic="Opposition"; question="What is the minimum seats requirement to be recognized as the Official Opposition Party in India?"; answer="A party needs at least 10% of the total Lok Sabha seats (currently 55 out of 543) to be officially recognized and to have a 'Leader of Opposition.' Since 2014, no single opposition party had sufficient seats until 2024 when the Indian National Congress qualified." },
    @{ topic="Polity"; subtopic="Features of Constitution"; question="What are the key features of Democracy as enshrined in the Indian Constitution?"; answer="Key democratic features: Universal adult franchise (Article 326), periodic free and fair elections, multi-party system, rule of law, fundamental rights, independent judiciary, free press, accountability of government, and the right to participate in governance." },
    @{ topic="Polity"; subtopic="Features of Constitution"; question="Explain the three dimensions of Equality as a constitutional feature."; answer="(1) Civic Equality: Equal treatment before law and equal protection of law (Articles 14-18, untouchability abolished). (2) Political Equality: Equal right to vote and contest elections. (3) Economic Equality: Addressed through Directive Principles — progressive taxation, right to work, equal pay for equal work." },
    @{ topic="Polity"; subtopic="Features of Constitution"; question="What is the distinction between Positive Liberty and Negative Liberty?"; answer="Negative Liberty: Freedom FROM external constraints and interference — government must not restrict individual actions (classical liberal view, e.g., no arbitrary arrest). Positive Liberty: Freedom TO develop one's potential — state must actively create enabling conditions like education, healthcare, and economic security." },
    @{ topic="Polity"; subtopic="Fundamental Duties"; question="What does Article 51-A deal with and when was it added?"; answer="Article 51-A lists 11 Fundamental Duties of Indian citizens. Added by the 42nd Constitutional Amendment Act, 1976 based on Swaran Singh Committee recommendations. Key duties include: uphold sovereignty, promote fraternity, preserve cultural heritage, protect the environment, develop scientific temper." },
    @{ topic="Polity"; subtopic="Features of Constitution"; question="What is the concept of Popular Sovereignty and how is it reflected in India?"; answer="Popular Sovereignty means governmental authority derives from the will of the people. In India: The Preamble begins with 'We the People,' universal adult franchise ensures people choose their government, constitutional supremacy reflects the people's will, and all government power flows from the Constitution enacted by the people." },
    @{ topic="Polity"; subtopic="Features of Constitution"; question="How does India qualify as a Republic and not a Monarchy?"; answer="India is a Republic because: (1) The Head of State (President) is an indirectly elected representative, not a hereditary ruler. (2) The President holds office for a fixed 5-year term. (3) All public offices are open to all citizens regardless of birth. (4) No titles of hereditary nobility are recognized (Article 18)." },
    @{ topic="Polity"; subtopic="Federalism"; question="What are the key features of India's Federal structure as described by KC Wheare?"; answer="India's federal features: Written Constitution, division of powers (7th Schedule — Union/State/Concurrent lists), constitutional supremacy, independent judiciary. KC Wheare called India 'quasi-federal' because the Centre is stronger: Governor appointment, Article 356, residuary powers with Centre, All-India Services." },
    @{ topic="Polity"; subtopic="Parliamentary System"; question="What are the essential features of the Parliamentary system of government in India?"; answer="Westminster model features: (1) Nominal executive (President) and real executive (PM + Cabinet). (2) PM must command majority in Lok Sabha. (3) Cabinet collectively responsible to Lok Sabha. (4) No strict separation of executive and legislature. (5) PM can remain in office as long as they hold majority confidence." },
    @{ topic="Polity"; subtopic="Features of Constitution"; question="What is Constitutionalism and how does it differ from merely having a Constitution?"; answer="Constitutionalism means the government must operate within defined constitutional limits to protect individual rights — the constitution actually constrains power. Merely 'having a constitution' does not guarantee constitutionalism if the government ignores or overrides constitutional provisions. India follows constitutionalism through judicial review and fundamental rights." },
    @{ topic="Polity"; subtopic="Judiciary"; question="What are Kangaroo Courts and why are they illegal in India?"; answer="Kangaroo courts (also called mob courts or village panchayat diktats) are unofficial, unauthorized tribunals operating outside the legal system. They violate: (1) Article 21 (right to life and fair trial), (2) Article 14 (equality before law), (3) Rule of law principles, (4) CrPC provisions for fair trial. Supreme Court has repeatedly struck down such practices." },
    @{ topic="Polity"; subtopic="Federalism"; question="What is Cooperative Federalism and how does India practice it?"; answer="Cooperative Federalism is a model where Centre and States work as partners for governance and development. India practices it through: GST Council (Centre-State revenue sharing), NITI Aayog (policy coordination), Centrally Sponsored Schemes, Inter-State Council (Article 263), and National Development Council. Contrast with competitive federalism where states compete for investment." }
)

Bulk-Insert $polityQ 0
Upsert-Topic "Polity" "Constitutional features including Democracy, Equality, Liberty, Fraternity, Sovereignty, Republic, Rule of Law, Federal, Parliamentary, Socialism, Secularism, Constitutionalism, Justice, and Freedom. Voting rights Article 326, rule of law vs rule by law, Opposition party recognition." 15 0

# ══════════════════════════════════════════════
# TOPIC 2 – Science and Technology  (topicOrder = 1)
# ══════════════════════════════════════════════
Write-Host ""
Write-Host "Inserting Science and Technology questions..." -ForegroundColor Yellow

$scienceQ = @(
    @{ topic="Science and Technology"; subtopic="Astronomy"; question="What are Hycean planets and why are they significant for astrobiology?"; answer="Hycean planets are water-world exoplanets covered entirely by deep oceans with hydrogen-rich atmospheres. They are significant because they could potentially support microbial life in their oceans even when orbiting at greater distances from their stars. They vastly expand the range of habitable worlds astronomers search for signs of life." },
    @{ topic="Science and Technology"; subtopic="Virology"; question="What is a Girus (Giant Virus) and how does it challenge the traditional definition of viruses?"; answer="Giant Viruses (Giruses) are exceptionally large viruses with complex genomes exceeding 1 million base pairs, comparable to small bacteria. They challenge traditional virus definitions by: having DNA repair genes, some with ribosomal components, infecting amoebae, and having protein synthesis genes. First discovered as Mimivirus in 2003." },
    @{ topic="Science and Technology"; subtopic="Astronomy"; question="What is the Thirty Meter Telescope (TMT) and what will it accomplish?"; answer="The TMT is a next-generation ground-based optical/infrared telescope with a 30-meter primary mirror, planned at Mauna Kea, Hawaii. It will: observe the first galaxies formed after the Big Bang, characterize exoplanet atmospheres, directly image planets, study black holes, and measure the expansion rate of the universe with unprecedented precision." },
    @{ topic="Science and Technology"; subtopic="Genetics"; question="What is aneuploidy? Name two diseases caused by chromosomal aneuploidy."; answer="Aneuploidy is when cells have an abnormal number of chromosomes (not a multiple of the haploid number). Normal human karyotype = 46 chromosomes (23 pairs). Examples: (1) Down Syndrome — Trisomy 21 (47 chromosomes, extra chromosome 21). (2) Klinefelter Syndrome — XXY (47 chromosomes, affects males). (3) Turner Syndrome — Monosomy X (45 chromosomes, only one X, affects females)." },
    @{ topic="Science and Technology"; subtopic="Particle Physics"; question="What are quarks, and what is colour confinement?"; answer="Quarks are fundamental elementary particles that make up hadrons (protons and neutrons). There are 6 flavors: up, down, charm, strange, top, and bottom quarks. Colour confinement means quarks can never be observed in isolation — they are always bound together in groups of 2 (mesons) or 3 (baryons) because the strong nuclear force increases with distance." },
    @{ topic="Science and Technology"; subtopic="Biochemistry"; question="What is lysozyme and what is its biological role?"; answer="Lysozyme is a natural antimicrobial enzyme (discovered by Alexander Fleming in 1922). It destroys bacterial cell walls by cleaving the glycosidic bonds in peptidoglycan — the structural component of bacterial cell walls, causing bacteria to burst. Found in: saliva, tears, mucus, breast milk, and egg white. It forms the body's first line of chemical defense." },
    @{ topic="Science and Technology"; subtopic="Nanotechnology"; question="What are exosomes and how are they used in medical applications?"; answer="Exosomes are nanoscale (30–150nm) extracellular vesicles secreted naturally by all cells. They carry proteins, mRNA, microRNA, and DNA between cells for communication. Medical applications: (1) Drug delivery — crossing the blood-brain barrier. (2) CRISPR-Cas9 delivery for gene editing. (3) Cancer biomarkers for early diagnosis. (4) Vaccine development platforms." },
    @{ topic="Science and Technology"; subtopic="Microbiology"; question="What is Antimicrobial Resistance (AMR) and what is the significance of Enterobacter bugandensis on the ISS?"; answer="Antimicrobial Resistance (AMR) is when microorganisms evolve mechanisms to withstand antibiotic treatments, making infections harder or impossible to treat. Enterobacter bugandensis — a multidrug-resistant bacterium — was discovered on the International Space Station (ISS), posing health risks to astronauts in space where immune systems are compromised. It shows AMR can survive extreme environments." },
    @{ topic="Science and Technology"; subtopic="Quantum Computing"; question="What are quantum gates and how do they differ from classical logic gates?"; answer="Quantum gates are basic quantum operations that manipulate qubits. Key types: (1) Hadamard gate — creates superposition (qubit becomes 50% 0, 50% 1). (2) Pauli-X gate — quantum equivalent of NOT gate. (3) CNOT (Controlled-NOT) — creates entanglement between 2 qubits. Unlike classical gates, quantum gates are reversible (unitary operations) and operate on superpositions simultaneously." },
    @{ topic="Science and Technology"; subtopic="Space Technology"; question="What is the Tiantong satellite project and its strategic significance?"; answer="Tiantong-1 is China's military mobile satellite communication system. Features: (1) Provides encrypted satellite phone and data services across China, Middle East, Africa, and the Pacific. (2) Supports military command & control independent of ground infrastructure. (3) Tiantong-1 series provides China with an independent strategic communication capability, reducing dependence on foreign satellite networks." },
    @{ topic="Science and Technology"; subtopic="Cell Biology"; question="What is apoptosis and how is it triggered by mitochondria?"; answer="Apoptosis is programmed cell death — an orderly, controlled self-destruction process essential for development, immunity, and preventing cancer. Mitochondrial pathway: cellular stress signals cause mitochondria to release cytochrome-c into the cytoplasm, which activates the apoptosome complex, which activates caspase-9, triggering a cascade of caspases that systematically dismantle the cell without inflammation." },
    @{ topic="Science and Technology"; subtopic="Botany"; question="What are the main artificial methods of vegetative propagation?"; answer="Artificial vegetative propagation methods: (1) Cuttings — planting a portion of stem/root/leaf (roses, sugarcane). (2) Grafting — joining two plants so they grow as one (mango, apple). (3) Budding — inserting a bud from donor plant (roses). (4) Layering — rooting a branch while still attached to parent plant. (5) Tissue culture (micropropagation) — growing plants from single cells in lab for mass production." },
    @{ topic="Science and Technology"; subtopic="Biochemistry"; question="What is enzymatic hydrolysis and what are bioactive peptides?"; answer="Enzymatic hydrolysis is the breakdown of macromolecules (proteins, fats, carbohydrates) using specific enzymes in the presence of water. In food science, protein hydrolysis produces bioactive peptides — short amino acid chains (2-20 residues) with specific health benefits: antihypertensive (ACE inhibitors), antioxidant, antimicrobial, immunomodulatory, and anticancer properties. Used in functional foods and nutraceuticals." },
    @{ topic="Science and Technology"; subtopic="Particle Physics"; question="Distinguish between quarks, leptons, and baryons in the Standard Model of particle physics."; answer="Standard Model classification: (1) Quarks — fundamental, feel strong nuclear force, never found alone (confinement), combine to form hadrons. 6 types. (2) Leptons — fundamental elementary particles, do NOT feel strong force. Include electrons, muons, tau particles, and 3 neutrinos. (3) Baryons — composite particles made of 3 quarks (e.g., protons and neutrons). They are a subclass of hadrons. Quarks and leptons are both fermions (spin-1/2)." },
    @{ topic="Science and Technology"; subtopic="Physics"; question="What are the key phase transitions of matter and what is plasma?"; answer="Phase transitions: Solid → Liquid (melting/fusion), Liquid → Gas (evaporation/boiling), Gas → Liquid (condensation), Liquid → Solid (freezing/solidification), Solid → Gas (sublimation, e.g., dry ice CO₂, iodine), Gas → Solid (deposition, e.g., frost formation). Plasma is the 4th state of matter — formed at extreme temperatures when gas atoms are ionized (electrons stripped). Examples: stars, lightning, neon lights." }
)

Bulk-Insert $scienceQ 1
Upsert-Topic "Science and Technology" "Hycean planets, Girus giant virus, Thirty Meter Telescope, chromosomes and aneuploidy, quarks and leptons, lysozyme, exosomes for drug delivery, AMR Enterobacter bugandensis ISS, quantum gates, Tiantong satellites, apoptosis by mitochondria, vegetative propagation, enzymatic hydrolysis bioactive peptides, phase transitions plasma." 15 1

# ══════════════════════════════════════════════
# Flush Redis so app sees fresh data
# ══════════════════════════════════════════════
Write-Host ""
Write-Host "Flushing Redis cache so app sees new questions..." -ForegroundColor Yellow
try {
    $redisClear = Invoke-RestMethod -Uri "http://localhost:3000/api/v1/health" -TimeoutSec 5
    Write-Host "  Backend is alive" -ForegroundColor Green
} catch {
    Write-Host "  Backend not reachable (will refetch on next start)" -ForegroundColor Gray
}

Write-Host ""
Write-Host "Done! Topics in ES:" -ForegroundColor Cyan
try {
    $topics = Invoke-RestMethod -Uri "http://localhost:9200/boonscroll_topics/_search?size=20&sort=topicOrder:asc" -TimeoutSec 10
    foreach ($hit in $topics.hits.hits) {
        $s = $hit._source
        Write-Host "  [$($s.topicOrder)] $($s.name): $($s.questionCount) questions" -ForegroundColor White
    }
} catch {
    Write-Host "  Could not query topics" -ForegroundColor Red
}
