from fastapi import FastAPI
from datetime import datetime, timedelta
from pathlib import Path
import sqlite3
import random
from fastapi.params import Header
from google.oauth2 import id_token
from google.auth.transport import requests

db_name = Path(__file__).resolve().with_name("hr_wordle_common.db")

app = FastAPI()

conn = sqlite3.connect(db_name)
cursor = conn.cursor()
cursor.execute("""SELECT COUNT(*) FROM words""")
count = cursor.fetchone()[0]
print(f"Database initialized with {count} words.")
conn.close()

@app.get("/")
def read_root():
    return {"message": datetime.now()}

@app.get("/words")
def words():
    conn = sqlite3.connect(db_name)
    cursor = conn.cursor()
    
    cursor.execute("SELECT * FROM words")
    rows = cursor.fetchall()
    conn.close()
    
    print(f"Fetched {len(rows)} words from the database.")
    return rows

@app.get("/generate-word-day")
def generate_word_day():
    conn = sqlite3.connect(db_name)
    cursor = conn.cursor()
    
    cursor.execute("DROP TABLE IF EXISTS word_day")
    cursor.execute("""
        CREATE TABLE IF NOT EXISTS word_day (
            id INTEGER PRIMARY KEY,
            word_id INTEGER NOT NULL,
            date DATE NOT NULL,
            FOREIGN KEY (word_id) REFERENCES words(id)
        )
        """)
    
    cursor.execute("SELECT id FROM words ORDER BY RANDOM()")
    current_date = datetime.now().date()
    for word in cursor.fetchall():
            cursor.execute("INSERT INTO word_day (word_id, date) VALUES (?, ?)", (word[0], current_date))
            conn.commit()
            current_date += timedelta(days=1)
            print(f"Inserted word ID {word[0]} for date {current_date}")
    conn.close()
    return {"message": "Word of the day generated."}

day_dict = dict()
@app.get("/word-of-the-day")
def word_of_the_day(check_word: str, id_token: str = Header(...)):
    user_id = verify_google_id_token(id_token)["sub"]
    if not user_id:
        return {"message": "Invalid Google ID token."}
    conn = sqlite3.connect(db_name)
    cursor = conn.cursor()

    current_date = datetime.now().date()
    cursor.execute("SELECT word_id FROM word_day WHERE date = ?", (current_date,))
    word_id = cursor.fetchone()

    if word_id:
        cursor.execute("SELECT * FROM words WHERE id = ?", (word_id[0],))
        word = cursor.fetchone()
        conn.close()
        
        if user_id not in day_dict:
            day_dict[user_id] = 1
        word_correctness = get_correctness(word[1], check_word)
        print(day_dict[user_id])
        if word_correctness == [2,2,2,2,2] or day_dict[user_id] == 6:
            del day_dict[user_id]
            return {
                "word_correctness": word_correctness,
                "word": {
                    "id": word[0],
                    "rijec": word[1],
                    "vrsta": word[2],
                    "definicija": word[3]
                }
            }
        else:
            day_dict[user_id] += 1
            return {"word_correctness": word_correctness, "word": None}
        
    
    conn.close()
    return {"message": "No word of the day found for today."}

@app.get("/word-of-the-day-hint")
def word_of_the_day_hint(id_token: str = Header(...)):
    user_id = verify_google_id_token(id_token)["sub"]
    if not user_id:
        return {"message": "Invalid Google ID token."}
    conn = sqlite3.connect(db_name)
    cursor = conn.cursor()

    current_date = datetime.now().date()
    cursor.execute("SELECT word_id FROM word_day WHERE date = ?", (current_date,))
    word_id = cursor.fetchone()

    if word_id:
        cursor.execute("SELECT * FROM words WHERE id = ?", (word_id[0],))
        word = cursor.fetchone()
        conn.close()
        print(f"Hint for word of the day: {word[3]}")
        return word[3]
    

random_dict = dict()
@app.get("/random-word")
def random_word(check_word: str, id_token: str = Header(...)):
    user_id = verify_google_id_token(id_token)["sub"]
    if not user_id:
        return {"message": "Invalid Google ID token."}
    
    conn = sqlite3.connect(db_name)
    cursor = conn.cursor()
    id = None
    if user_id not in random_dict:
        id = random.randint(1, count)
        random_dict[user_id] = (1, id)
    else:
        id = random_dict[user_id][1]
        print(f"Using existing key: {user_id}, ID: {id}")
    cursor.execute("SELECT * FROM words WHERE ID = ?", (int(id),))
    word = cursor.fetchone()
    conn.close()

    word_correctness = get_correctness(word[1], check_word)
    if word_correctness == [2,2,2,2,2] or random_dict[user_id][0] == 6:
        del random_dict[user_id]
        return {
            "word_correctness": word_correctness,
            "word": {
                "id": word[0],
                "rijec": word[1],
                "vrsta": word[2],
                "definicija": word[3]
            }
        }
    else:
        random_dict[user_id] = (random_dict[user_id][0] + 1, id)
        return {"word_correctness": word_correctness, "word": None}
    
@app.get("/random-word-hint")
def random_word_hint(id_token: str = Header(...)):
    user_id = verify_google_id_token(id_token)["sub"]
    if not user_id:
        return {"message": "Invalid Google ID token."}
    
    conn = sqlite3.connect(db_name)
    cursor = conn.cursor()
    id = None
    if user_id not in random_dict:
        id = random.randint(1, count)
        random_dict[user_id] = (0, id)
    else:
        id = random_dict[user_id][1]
        print(f"Using existing key: {user_id}, ID: {id}")
    cursor.execute("SELECT * FROM words WHERE ID = ?", (int(id),))
    word = cursor.fetchone()
    conn.close()
    return word[3]
    

def replace_diagraphs(word: str):
    return word.replace("lj", ".").replace("nj", "!").replace("dž", "?")

def get_correctness(word: str, check_word: str):
    replaced_word = replace_diagraphs(word)
    replaced_check_word = replace_diagraphs(check_word)
    word_correctness = [0,0,0,0,0]
    
    temp_word = list(replaced_word)
    for i in range(len(replaced_check_word)):
        if replaced_check_word[i] == temp_word[i]:
            word_correctness[i] = 2
            temp_word[i] = " "
    for i in range(len(replaced_check_word)):
        if word_correctness[i] != 2 and replaced_check_word[i] in temp_word:
            word_correctness[i] = 1
    print(f"Word: {word}, Check Word: {check_word}, Correctness: {word_correctness}")
    return word_correctness

def verify_google_id_token(token):
    try:
        CLIENT_ID = "573865156199-jf5oi8igqqbq996lpohsvnuoe8a7njip.apps.googleusercontent.com"
        
        idinfo = id_token.verify_oauth2_token(token, requests.Request(), CLIENT_ID)
        return idinfo

    except ValueError as e:
        print(f"Invalid token: {e}")
        return None