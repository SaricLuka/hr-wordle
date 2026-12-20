from openai import OpenAI
import sqlite3
from pathlib import Path

def count_letters(word):
    i = 0
    count = 0
    while i < len(word):
        if word[i:i+2] in ("lj", "nj", "dž"):
            count += 1
            i += 2
        else:
            count += 1
            i += 1
    return count

filename = "HR_Txt-624.txt"
filename2 = "HR_Txt-624_filtered.txt"
qualified_type = ['imenica', 'pridjev', 'glagol', 'prilog', 'zamjenica', 'prijedlog', 'veznik', 'broj' ]
qualified_cat = [str(x) for x in [25, 27, 32, 33, 36, 38, 45, 48, 49, 50, 51, 52, 53, 54, 55, 58, 60, 61, 62, 65, 67, 69, 70, 76, 95, 97, 102, 103, 105, 106, 107, 109, 110, 136, 138, 139,
    301, 302, 303, 304, 305, 306, 307, 308, 999]]
words = {}

if not Path(filename).is_file():
    raise FileNotFoundError(filename)
client = OpenAI()

conn = sqlite3.connect("words.db")
cursor = conn.cursor()

conn.execute("PRAGMA journal_mode=WAL;")

cursor.execute("DROP TABLE IF EXISTS words")
cursor.execute("""
CREATE TABLE IF NOT EXISTS words (
    id INTEGER PRIMARY KEY,
    rijec TEXT,
    vrsta TEXT,
    definicija TEXT
)
""")

with open(filename, "r", encoding="utf-8") as file:
    for line in file:
        columns = line.strip().split("\t")
        word = columns[1]
        cat = columns[2]
        type = columns[-1]
        if (cat in qualified_cat or (cat == "" and type in qualified_type)) and count_letters(word) == 5 and not word[0].isupper():
                if word not in words:
                    words[word] = [type]
                elif type not in words[word]:
                    words[word].append(type)
                
sorted_words = dict(sorted(words.items()))
print(len(sorted_words))



#with open(filename2, "w", encoding="utf-8") as file:
for word, word_type in sorted_words.items():
    print(f"Processing word: {word} with types: {', '.join(word_type)}")
    completion = client.chat.completions.create(
        model="gpt-4o",
        store=True,
        messages=[
            {"role": "system", "content": "Ti si hrvatski jezični asistent koji daje vrlo kratke definicije hrvatskih riječi koje su točne. (Pobrini se da su definicije točne, pretraži interent ako nisi siguran). Nikada ne ponavljaš riječ u definiciji. Samo daješ kratki opis značenja za predanu riječ i vrste."},
            {"role": "user", "content": "Riječ i vrsta/e:\n" f"{word}\t{', '.join(word_type)}"}
        ]
    )
    cursor.execute("INSERT INTO words (rijec, vrsta, definicija) VALUES (?, ?, ?)", (word, ', '.join(word_type), completion.choices[0].message.content.strip()))
    conn.commit()
        #file.write(f"{word}\t{', '.join(word_type)}\t{"des"}\n")
        

