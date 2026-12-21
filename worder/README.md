# Worder

Run these commands from the `worder` directory with [uv](https://docs.astral.sh/uv/) installed.

## Run the API

From the `worder` directory, start Uvicorn with this command.

```powershell
uv run uvicorn main:app --reload
```

`uv run main.py` initializes the database and exits because `main.py` defines
the FastAPI app but doesn't start a server.

Once you see the following line, leave the terminal open while using the app.
Press `Ctrl+C` to stop the server.

```text
Uvicorn running on http://127.0.0.1:8000 (Press CTRL+C to quit)
```

To check that the lockfile is up to date before starting the server, use
`--locked`.

```sh
uv run --locked uvicorn main:app --reload
```

uv uses Python 3.13 from `.python-version` and manages `.venv` automatically.
The API uses the bundled `hr_wordle_common.db`. Check [the word list](http://127.0.0.1:8000/words)
or [the API docs](http://127.0.0.1:8000/docs). The Android emulator reaches the host at
`http://10.0.2.2:8000`.

## Manage dependencies

Use `uv add PACKAGE` and `uv remove PACKAGE` for API dependencies.
Use `uv add --group generator PACKAGE` for generator-only packages.
After editing `pyproject.toml` manually, run `uv lock`. Commit both files together.

```sh
uv lock --check
uv sync --locked
uv pip check
```

## Optional dictionary generator

The API runs without this step. To generate a separate dictionary, place
`HR_Txt-624.txt` from [the Croatian dictionary](https://github.com/gigaly/rjecnik-hrvatskih-jezika)
in this directory and set `OPENAI_API_KEY` in your environment.

Running the generator replaces the `words` table in `words.db` and sends words to
the OpenAI API. Usage charges may apply. Back up any existing output first.

```sh
uv run --locked --group generator python words.py
```
