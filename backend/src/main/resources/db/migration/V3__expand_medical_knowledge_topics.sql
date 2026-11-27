-- Flyway Migration V3: Expand Medical Knowledge Base with Primary Care Topics
-- Traceable clinical evidence from MedlinePlus (U.S. NLM), NHS England, and WHO

INSERT IGNORE INTO medical_knowledge_topic
(source_id, topic_code, title, canonical_url, last_reviewed_date, summary, key_symptoms, recommended_actions, red_flags, content_hash)
VALUES
('MEDLINEPLUS', 'abdominal-pain', 'Abdominal Pain Overview', 'https://medlineplus.gov/abdominalpain.html', '2023-10-18',
 'Abdominal pain is discomfort felt anywhere between the chest and groin. Most mild abdominal pain is benign, related to indigestion, mild gastroenteritis, or gas, but severe or progressive pain requires prompt medical assessment.',
 'abdominal pain, stomach ache, stomach cramps, belly pain, gut discomfort, abdominal cramps',
 'Rest comfortably in a reclined position; Sip clear fluids or water slowly; Eat small bland meals (bananas, rice, crackers); Avoid non-steroidal anti-inflammatory drugs (NSAIDs) if gastrointestinal irritation is suspected.',
 'Sudden severe or agonizing abdominal pain, rigid or board-like abdomen, vomiting blood or passing black/tarry stools, persistent high fever, or pain radiating to the back or shoulder',
 'hash_medlineplus_abdpain_01'),

('NHS_UK', 'rashes-adults', 'Rashes in Adults', 'https://www.nhs.uk/conditions/rashes-in-adults/', '2023-11-14',
 'A rash is an area of irritated or swollen skin. Many rashes are itchy, red, painful, and irritated. Causes include viral infections, allergic contact dermatitis, heat, or eczema.',
 'rash, skin rash, hives, skin redness, itching, itchy skin, dermatitis, eczema',
 'Wash the affected area gently with mild soap and warm water; Apply a cool, damp compress to reduce itching; Avoid scratching to prevent secondary bacterial infection; Wear loose cotton clothing.',
 'Rash that does not fade when pressed with a glass (non-blanching petechial rash), rash accompanied by difficulty breathing, facial or tongue swelling, or rapidly spreading purple spots with fever',
 'hash_nhs_rash_01'),

('MEDLINEPLUS', 'nausea-vomiting', 'Nausea and Vomiting', 'https://medlineplus.gov/nauseaandvomiting.html', '2023-09-22',
 'Nausea is feeling an urge to vomit. It often happens before vomiting. Most episodes of acute nausea and vomiting are caused by viral gastroenteritis, foodborne illness, or motion sickness.',
 'nausea, vomiting, throwing up, upset stomach, motion sickness, feeling sick',
 'Sip small amounts of clear fluids (water, oral rehydration solutions, diluted electrolyte drinks); Wait until nausea subsides before reintroducing bland foods; Avoid greasy, fried, or strongly spiced foods.',
 'Inability to keep fluids down for more than 24 hours, signs of severe dehydration (dry mouth, little to no urination, extreme dizziness), vomiting blood or dark coffee-ground material, or severe abdominal pain',
 'hash_medlineplus_nausea_01'),

('NHS_UK', 'back-pain', 'Back Pain', 'https://www.nhs.uk/conditions/back-pain/', '2023-08-30',
 'Back pain, particularly in the lower back, is very common and usually improves within a few weeks or months. Most back pain is non-specific (musculoskeletal strain) and not caused by serious disease.',
 'back pain, lower back pain, lumbar strain, stiff back, spine ache, muscle spasm',
 'Stay as active as possible and continue normal daily activities gently; Apply hot or cold compression packs to the affected area; Practice gentle stretching and avoid prolonged bed rest.',
 'Loss of bowel or bladder control, numbness or tingling around genitals or buttocks (cauda equina syndrome warning), progressive weakness in legs, or back pain with unexplained fever and weight loss',
 'hash_nhs_back_pain_01'),

('WHO', 'diarrhoeal-disease', 'Diarrhoeal Disease Management', 'https://www.who.int/news-room/fact-sheets/detail/diarrhoeal-disease', '2024-02-12',
 'Diarrhoeal disease is the passage of three or more loose or liquid stools per day. It is usually a symptom of an infection in the intestinal tract. The most severe threat posed by diarrhoea is dehydration.',
 'diarrhea, diarrhoea, loose stools, watery stools, frequent bowel movements, stomach bug',
 'Rehydrate immediately with oral rehydration salts (ORS) or clean water with electrolytes; Continue feeding with nutrient-rich foods; Avoid sugary drinks, alcohol, and caffeine which can worsen fluid loss.',
 'Signs of severe dehydration (sunken eyes, extreme thirst, lack of tears, lethargy), blood or mucus in the stool, high fever, or diarrhea lasting more than 7 days in adults',
 'hash_who_diarrhoea_01'),

('NHS_UK', 'allergies', 'Allergies and Mild Allergic Reactions', 'https://www.nhs.uk/conditions/allergies/', '2023-12-08',
 'An allergy is an immune system reaction to a substance such as pollen, pet dander, foods, or insect stings. Mild symptoms affect the nose, eyes, and skin, while severe reactions require emergency treatment.',
 'allergies, allergic reaction, sneezing, runny nose, watery eyes, hay fever, itchy eyes',
 'Identify and avoid known allergen triggers; Rinse nasal passages with saline solution to remove airborne allergens; Keep windows closed during high pollen counts.',
 'Swelling of the lips, tongue, throat, or mouth, difficulty breathing or speaking, sudden feeling of dizziness, collapse, or anaphylaxis (requires immediate epinephrine and emergency 911/112 response)',
 'hash_nhs_allergy_01');
