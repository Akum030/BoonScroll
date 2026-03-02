# BoonScroll ES seeds - ASCII safe
$ES = "http://localhost:9200"
$NOW = (Get-Date -Format "yyyy-MM-ddTHH:mm:ssZ")

function Make-Doc($id, $q, $a, $topic, $sub, $qOrder, $tOrder) {
    return [PSCustomObject]@{
        id = $id
        question = $q
        answer = $a
        topic = $topic
        subtopic = $sub
        category = "general"
        difficulty = "medium"
        tags = @()
        sourcePageNumber = 0
        sourceType = "owner-notes"
        questionOrder = $qOrder
        topicOrder = $tOrder
        imageUrl = ""
        viewCount = 0
        relevanceScore = 1.0
        generatedAt = $NOW
    } | ConvertTo-Json -Compress
}

function Bulk-Docs($docs, $index) {
    $lines = @()
    foreach ($d in $docs) { $lines += "{`"index`":{`"_index`":`"$index`"}}"; $lines += $d }
    $body = ($lines -join "`n") + "`n"
    $r = Invoke-RestMethod -Uri "$ES/_bulk" -Method Post -Body $body -ContentType "application/x-ndjson" -TimeoutSec 30
    $errs = $r.items | Where-Object { $_.index.error }
    if ($errs) { Write-Host "Errors: $($errs.Count)" -ForegroundColor Red } else { Write-Host "OK: $($docs.Count) docs" -ForegroundColor Green }
}

function Upsert-Topic($name, $summary, $count, $order) {
    $id = "topic_" + ($name.ToLower() -replace '\s+','_')
    $b = @{ name=$name; summary=$summary; processedAt=$NOW; questionCount=$count; topicOrder=$order } | ConvertTo-Json
    Invoke-RestMethod -Uri "$ES/boonscroll_topics/_doc/$id`?refresh=true" -Method Put -Body $b -ContentType "application/json" -TimeoutSec 10 | Out-Null
    Write-Host "Topic upserted: $name" -ForegroundColor Green
}

# Delete old sample Polity data first
Write-Host "Clearing old Polity questions from ES..." -ForegroundColor Yellow
$delBody = '{"query":{"match":{"topic.keyword":"Polity"}}}'
try { Invoke-RestMethod -Uri "$ES/boonscroll_questions/_delete_by_query" -Method Post -Body $delBody -ContentType "application/json" -TimeoutSec 20 | Out-Null } catch {}

# === POLITY (topicOrder=0) ===
Write-Host "Inserting Polity..." -ForegroundColor Cyan
$pDocs = @(
    (Make-Doc ([guid]::NewGuid()) "What is Article 326 of the Indian Constitution?" "Article 326 provides the constitutional basis for the Right to Vote (universal adult franchise). It is a constitutional right, NOT a fundamental right. All citizens above 18 years have the right to vote irrespective of religion, race, caste, or sex." "Polity" "Voting Rights" 0 0),
    (Make-Doc ([guid]::NewGuid()) "What is the difference between Rule of Law and Rule by Law?" "Rule of Law: No one is above the law; law applies equally to all including the government - based on AV Dicey concept. Rule by Law: Government uses law as a tool to serve its own interests, characteristic of authoritarian regimes where law does not constrain government." "Polity" "Rule of Law" 1 0),
    (Make-Doc ([guid]::NewGuid()) "What is the difference between Territory of India and Union of India?" "Union of India (Article 300) includes only States and Union Territories. Territory of India is broader - includes States, UTs, and any future acquired territories. All territories of India form Union of India, but Union of India does not cover territories not formally incorporated." "Polity" "Constitutional Geography" 2 0),
    (Make-Doc ([guid]::NewGuid()) "What seats minimum does a party need for Official Opposition status in India?" "A party needs at least 10 percent of total Lok Sabha seats (55 out of 543) for official Opposition recognition and to have a Leader of Opposition (LoP). Since 2014, no single party met this threshold until 2024 when Congress qualified with adequate seats." "Polity" "Parliament" 3 0),
    (Make-Doc ([guid]::NewGuid()) "What are the essential features of Democracy in the Indian Constitution?" "Key democratic features include: Universal adult franchise (Article 326), periodic free and fair elections, multi-party system, rule of law, fundamental rights protection, independent judiciary, free press, accountability of government, protection of civil liberties, and right to information." "Polity" "Democracy" 4 0),
    (Make-Doc ([guid]::NewGuid()) "Explain the three forms of Equality as a constitutional feature of India." "Three dimensions: (1) Civic Equality - equal treatment before law, equal protection (Articles 14-18, no untouchability). (2) Political Equality - equal voting rights, right to contest elections regardless of background. (3) Economic Equality - addressed via Directive Principles, progressive taxation, equal pay, right to livelihood." "Polity" "Equality" 5 0),
    (Make-Doc ([guid]::NewGuid()) "What is the distinction between Positive Liberty and Negative Liberty?" "Negative Liberty: Freedom FROM external constraints - government must not interfere with individual actions (no arbitrary arrest, no censorship). Positive Liberty: Freedom TO develop potential - state must actively create enabling conditions like education, healthcare, economic security for individuals to exercise real freedom." "Polity" "Liberty" 6 0),
    (Make-Doc ([guid]::NewGuid()) "What does Article 51-A deal with and when was it inserted?" "Article 51-A lists 11 Fundamental Duties of citizens, inserted by 42nd Constitutional Amendment 1976 (Swaran Singh Committee). Key duties: uphold sovereignty and integrity, promote fraternity and unity, preserve cultural heritage, protect environment, develop scientific temper and humanism, safeguard public property." "Polity" "Fundamental Duties" 7 0),
    (Make-Doc ([guid]::NewGuid()) "What is Popular Sovereignty and how is it reflected in Indian Constitution?" "Popular Sovereignty means government authority derives from the will of the people. Reflected in India through: Preamble beginning with We the People, universal adult franchise giving people power to choose government, elected representatives at all levels, constitutional supremacy reflecting the peoples collective will." "Polity" "Sovereignty" 8 0),
    (Make-Doc ([guid]::NewGuid()) "How does India qualify as a Republic and not a Monarchy?" "India is a Republic because: (1) Head of State (President) is an elected representative not a hereditary ruler. (2) President serves a fixed 5-year term. (3) All public offices open to every citizen. (4) No titles of hereditary nobility recognized (Article 18 abolishes titles). (5) Government derives legitimacy from elections." "Polity" "Republic" 9 0),
    (Make-Doc ([guid]::NewGuid()) "What are key features of India's Federal structure and why is it called quasi-federal?" "Federal features: written constitution, division of powers (7th Schedule - Union List 97 subjects, State List 61, Concurrent 52), constitutional supremacy, independent judiciary. KC Wheare called India quasi-federal because: Centre stronger than states, Governor appointment by Centre, Article 356 presidents rule, residuary powers with Centre, All-India Services." "Polity" "Federalism" 10 0),
    (Make-Doc ([guid]::NewGuid()) "What are the essential features of Parliamentary system of government in India?" "Westminster model features: (1) Nominal executive - President (titular head). (2) Real executive - PM and Cabinet. (3) PM must command Lok Sabha majority. (4) Cabinet collectively responsible to Lok Sabha. (5) No strict separation of executive and legislature. (6) PM can dissolve Lok Sabha (via President). (7) Opposition has formal recognized role." "Polity" "Parliamentary System" 11 0),
    (Make-Doc ([guid]::NewGuid()) "What is Constitutionalism and how does it differ from simply having a Constitution?" "Constitutionalism means government must operate within defined constitutional limits to protect individual rights - the constitution actually constrains governmental power. Just having a constitution does not guarantee constitutionalism if government overrides it. India enforces constitutionalism through judicial review, fundamental rights, and independent courts striking down unconstitutional laws." "Polity" "Constitutionalism" 12 0),
    (Make-Doc ([guid]::NewGuid()) "What are Kangaroo Courts and why are they illegal in India?" "Kangaroo courts are unofficial unauthorized tribunals (mob courts, village panchayat diktats) operating outside the legal system without legal authority. They are illegal because they violate: Article 21 (right to fair trial), Article 14 (equality before law), CrPC provisions for due process, and fundamental rule of law. Supreme Court has repeatedly struck down such practices as unconstitutional." "Polity" "Judiciary" 13 0),
    (Make-Doc ([guid]::NewGuid()) "What are the three dimensions of Justice in the Indian Preamble?" "Three dimensions in Preamble: (1) Social Justice - elimination of social inequalities, equal social status, no discrimination based on caste, gender, religion. (2) Economic Justice - equitable distribution of resources, no exploitation, right to livelihood. (3) Political Justice - equal political rights, one person one vote, right to contest elections regardless of background." "Polity" "Justice" 14 0)
)
Bulk-Docs $pDocs "boonscroll_questions"
Upsert-Topic "Polity" "Constitutional features of Indian polity: Democracy, Equality, Liberty, Fraternity, Sovereignty, Republic, Rule of Law, Federal, Parliamentary, Socialism, Secularism, Constitutionalism, Justice, Freedom. Voting rights Article 326, rule of law vs rule by law, opposition party recognition, kangaroo courts." 15 0

# === SCIENCE AND TECHNOLOGY (topicOrder=1) ===
Write-Host "Inserting Science and Technology..." -ForegroundColor Cyan
$sDocs = @(
    (Make-Doc ([guid]::NewGuid()) "What are Hycean planets and why are they significant for astrobiology?" "Hycean planets are water-world exoplanets covered entirely by deep oceans with hydrogen-rich atmospheres. They significantly expand the search for extraterrestrial life because they can potentially support microbial life in their oceans even at greater distances from stars. Hycean planets might be far more common than Earth-like rocky planets." "Science and Technology" "Astronomy" 0 1),
    (Make-Doc ([guid]::NewGuid()) "What is a Girus (Giant Virus) and how does it challenge traditional virus definitions?" "Giant Viruses (Giruses) have exceptionally large genomes exceeding 1 million base pairs, comparable to small bacteria. They challenge traditional definitions by having: DNA repair genes, some ribosomal component genes, protein synthesis capability, complex life cycles. First Mimivirus discovered in 2003. They blur boundary between viruses and cellular life." "Science and Technology" "Virology" 1 1),
    (Make-Doc ([guid]::NewGuid()) "What is the Thirty Meter Telescope (TMT) and what will it achieve?" "TMT is a next-generation ground-based optical and infrared telescope with a 30-meter segmented primary mirror, planned for Mauna Kea Hawaii. It will: observe the first galaxies formed after Big Bang, analyze exoplanet atmospheres for biosignatures, directly image planets around nearby stars, study supermassive black holes, and measure Hubble constant more precisely." "Science and Technology" "Astronomy" 2 1),
    (Make-Doc ([guid]::NewGuid()) "What is aneuploidy? Name diseases caused by chromosomal aneuploidy in humans." "Aneuploidy: cells with abnormal chromosome number (not a multiple of haploid n=23). Normal human karyotype = 46 chromosomes (23 pairs). Diseases: (1) Down Syndrome - Trisomy 21, 47 chromosomes, extra chromosome 21. (2) Klinefelter Syndrome - XXY, 47 chromosomes, affects males. (3) Turner Syndrome - Monosomy X, 45 chromosomes, only one X chromosome, affects females." "Science and Technology" "Genetics" 3 1),
    (Make-Doc ([guid]::NewGuid()) "What are quarks and what is colour confinement in particle physics?" "Quarks are fundamental elementary particles forming hadrons. There are 6 flavors: up, down, charm, strange, top, bottom. They carry fractional electric charges. Colour confinement means quarks can never exist in isolation - always bound in groups of 2 (mesons) or 3 (baryons) because strong nuclear force increases with distance, requiring infinite energy to separate them." "Science and Technology" "Particle Physics" 4 1),
    (Make-Doc ([guid]::NewGuid()) "What is lysozyme and where is it found in the human body?" "Lysozyme is a natural antimicrobial enzyme discovered by Alexander Fleming in 1922. It destroys bacterial cell walls by cleaving glycosidic bonds in peptidoglycan - the structural polymer of bacterial cell walls, causing bacteria to burst (lysis). Found abundantly in: saliva, tears, mucus secretions, breast milk, and egg white. It forms the bodys innate first-line chemical defense against bacteria." "Science and Technology" "Biochemistry" 5 1),
    (Make-Doc ([guid]::NewGuid()) "What are exosomes and how are they used in medical applications?" "Exosomes are nanoscale extracellular vesicles (30-150nm) secreted by all cells for intercellular communication. They carry proteins, mRNA, microRNA between cells. Medical applications: (1) Drug delivery across blood-brain barrier. (2) CRISPR-Cas9 gene editing delivery vehicle. (3) Cancer biomarkers for liquid biopsy diagnosis. (4) Vaccine development platforms. (5) Targeted cancer therapy." "Science and Technology" "Nanotechnology" 6 1),
    (Make-Doc ([guid]::NewGuid()) "What is Antimicrobial Resistance (AMR)? What is significant about Enterobacter bugandensis on ISS?" "AMR is when microorganisms evolve mechanisms to withstand antibiotic treatments, making infections untreatable. Enterobacter bugandensis is a multidrug-resistant bacterium discovered on the International Space Station (ISS), persisting despite regular cleaning. Significance: shows AMR can develop in extreme environments, poses health risks to astronauts with compromised immune systems in space, has no standard antibiotic treatment." "Science and Technology" "Microbiology" 7 1),
    (Make-Doc ([guid]::NewGuid()) "What are quantum gates and how do they differ from classical logic gates?" "Quantum gates are basic reversible quantum operations manipulating qubits. Key types: (1) Hadamard gate - creates superposition, qubit becomes 50-50 probability of 0 and 1. (2) Pauli-X gate - quantum NOT gate, flips qubit state. (3) CNOT (Controlled-NOT) - creates entanglement between two qubits. Unlike classical gates, quantum gates are reversible unitary operations and can operate on superpositions of states simultaneously." "Science and Technology" "Quantum Computing" 8 1),
    (Make-Doc ([guid]::NewGuid()) "What is the Tiantong satellite project and its strategic significance?" "Tiantong-1 is Chinas military mobile satellite communication system providing encrypted satellite phone and data services. It covers China, Middle East, Africa, and Pacific Ocean. Strategic significance: provides China independent communication infrastructure for military command and control without foreign dependency, supports People Liberation Army operations in remote areas, enables encrypted communications during conflict." "Science and Technology" "Space Technology" 9 1),
    (Make-Doc ([guid]::NewGuid()) "What is apoptosis and how does the mitochondrial pathway trigger it?" "Apoptosis is programmed cell death - orderly controlled self-destruction. Essential for: embryonic development, immune cell selection, preventing cancer. Mitochondrial (intrinsic) pathway: cellular stress signals mitochondria to release cytochrome-c into cytoplasm, cytochrome-c activates Apaf-1 forming apoptosome, which activates caspase-9, triggering downstream caspase cascade (caspase 3, 6, 7) that systematically dismantles cell without inflammation." "Science and Technology" "Cell Biology" 10 1),
    (Make-Doc ([guid]::NewGuid()) "What are the main artificial methods of vegetative propagation?" "Artificial vegetative propagation: (1) Cuttings - planting stem root or leaf portions (roses, sugarcane, money plant). (2) Grafting - permanently joining two plants to grow as one unit (mango, apple). (3) Budding - inserting a single bud from donor plant into rootstock (roses, citrus). (4) Layering - rooting a branch while still attached to parent (jasmine). (5) Tissue culture - growing whole plants from single cells in sterile lab conditions for mass clonal propagation." "Science and Technology" "Botany" 11 1),
    (Make-Doc ([guid]::NewGuid()) "What is enzymatic hydrolysis and what are bioactive peptides?" "Enzymatic hydrolysis breaks macromolecules using specific enzymes (proteases, lipases, amylases) with water. In protein hydrolysis: proteases cleave peptide bonds producing shorter peptide fragments. Bioactive peptides are short amino acid sequences (2-20 residues) released during hydrolysis with specific biological activities: antihypertensive (ACE inhibitors), antioxidant, antimicrobial, immunomodulatory, and anti-cancer properties. Used in functional foods and nutraceuticals." "Science and Technology" "Biochemistry" 12 1),
    (Make-Doc ([guid]::NewGuid()) "Distinguish between quarks, leptons, and baryons in the Standard Model of physics." "Standard Model: (1) Quarks - fundamental particles forming hadrons (protons, neutrons), feel strong nuclear force, never isolated (confinement), 6 flavors. (2) Leptons - fundamental particles not affected by strong force; include electrons, muons, tau particles, and 3 neutrino types; 6 types total. (3) Baryons - composite particles made of 3 quarks (protons, neutrons); subclass of hadrons. Both quarks and leptons are fermions with spin-1/2." "Science and Technology" "Particle Physics" 13 1),
    (Make-Doc ([guid]::NewGuid()) "What are the key phase transitions of matter and what is plasma?" "Phase transitions: Solid to Liquid (melting/fusion), Liquid to Gas (evaporation/boiling), Gas to Liquid (condensation), Liquid to Solid (freezing/solidification), Solid to Gas directly (sublimation: dry ice CO2, iodine), Gas to Solid (deposition: frost formation). Plasma is the 4th state of matter formed when gas atoms are ionized at extreme temperatures - electrons stripped from nuclei. Examples: stars (Sun), lightning bolts, neon/fluorescent lights, fusion reactors." "Science and Technology" "Physics" 14 1)
)
Bulk-Docs $sDocs "boonscroll_questions"
Upsert-Topic "Science and Technology" "Hycean planets, Girus giant virus, Thirty Meter Telescope, chromosomes and aneuploidy, quarks and colour confinement, lysozyme antimicrobial enzyme, exosomes drug delivery CRISPR, AMR Enterobacter bugandensis ISS, quantum gates Hadamard Pauli CNOT, Tiantong satellite China, apoptosis mitochondria cytochrome-c, vegetative propagation, enzymatic hydrolysis bioactive peptides, particle physics Standard Model, phase transitions plasma." 15 1

# Show results
Write-Host ""
Write-Host "=== Topics in ES ===" -ForegroundColor Cyan
try {
    $t = Invoke-RestMethod -Uri "$ES/boonscroll_topics/_search?size=20&sort=topicOrder:asc" -TimeoutSec 10
    foreach ($hit in $t.hits.hits) {
        $s = $hit._source
        Write-Host "  [$($s.topicOrder)] $($s.name) : $($s.questionCount) questions" -ForegroundColor White
    }
} catch { Write-Host "Cannot query topics" -ForegroundColor Red }

Write-Host ""
Write-Host "=== Question counts ===" -ForegroundColor Cyan
try {
    $p = Invoke-RestMethod -Uri "$ES/boonscroll_questions/_count?q=topic:Polity" -TimeoutSec 10
    $s = Invoke-RestMethod -Uri "$ES/boonscroll_questions/_count?q=topic:Science" -TimeoutSec 10
    Write-Host "  Polity questions: $($p.count)" -ForegroundColor White
    Write-Host "  Science questions: $($s.count)" -ForegroundColor White
} catch { Write-Host "Cannot count questions" -ForegroundColor Red }
