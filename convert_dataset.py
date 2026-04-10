import pandas as pd
import json
import os

def convert_csv_to_medical_json(csv_path, output_json):
    # STEP 1: LOAD DATASET
    if not os.path.exists(csv_path):
        print(f"Error: {csv_path} not found. Please place the Training.csv in this directory.")
        return

    df = pd.read_csv(csv_path)
    symptom_cols = [col for col in df.columns if col != 'prognosis']

    # STEP 2 & 4: PROCESS DATA & OPTIMIZATION
    processed_entries = []
    for _, row in df.iterrows():
        symptoms = [col.replace('_', ' ') for col in symptom_cols if row[col] != 0]
        if symptoms:
            entry = {
                "disease": str(row['prognosis']).strip(),
                "symptoms": symptoms,
                "advice": "Consult doctor for proper diagnosis"
            }
            processed_entries.append(entry)

    # Remove duplicates
    unique_data = []
    seen_signatures = set()
    for entry in processed_entries:
        signature = (entry['disease'], tuple(sorted(entry['symptoms'])))
        if signature not in seen_signatures:
            seen_signatures.add(signature)
            unique_data.append(entry)

    # Limit to 200 rows using sampling
    if len(unique_data) > 200:
        final_data = pd.DataFrame(unique_data).sample(n=200, random_state=1).to_dict(orient='records')
    else:
        final_data = unique_data

    # STEP 3: EXPORT JSON
    with open(output_json, 'w', encoding='utf-8') as f:
        json.dump(final_data, f, indent=4, ensure_ascii=False)

    print(f"Successfully exported {len(final_data)} entries to {output_json}")

if __name__ == "__main__":
    convert_csv_to_medical_json('Training.csv', 'medical_data.json')
