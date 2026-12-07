# Project Name: Wear House

## Team Information

### Team Members
- Sarah Zhang
- Lynn Bae
- Luiz Molnar
- Ostap Doroshenko

---

## Project Description

### Domain: Organization

Wear House is a Java Swing application for organizing clothing and creating reusable outfits.

Users can register clothing with images, names, types, and optional tags; search and manage their wardrobe; 
and create, edit, delete, and find saved outfits.

Clothing, outfits, tags, and their relationships are stored locally in SQLite.

Uploaded clothing photos have their background removed automatically, and the Wear House API turns each item into a
style vector. In the outfit editor, the application can then rank a whole clothing column by how well each item matches
the clothing already selected. Without the API, the application runs with local stand-ins (no background removal,
placeholder rankings).

---

## User Stories

### User Story 1: Register Clothing

- Owner: Sarah Zhang
- Related use case: UC1

As a user, I want to register clothing with a photo, name, and type so that I can keep track of my wardrobe.

### User Story 2: Find and Manage Clothing

- Owner: Sarah Zhang
- Related use case: UC1

As a user, I want to search, edit, and delete saved clothing so that my wardrobe stays organized and up to date.

### User Story 3: Label Clothing

- Owner: Sarah Zhang
- Related use case: UC1

As a user, I want to assign tags to clothing so that I can organize and find items by their attributes or intended use.

### User Story 4: Create Outfits

- Owner: Lynn Bae
- Related use case: UC2

As a user, I want to combine saved clothing into a named outfit so that I can reuse the combination later.

### User Story 5: Manage Outfits

- Owner: Lynn Bae
- Related use case: UC2

As a user, I want to edit, delete, and find saved outfits so that I can maintain my outfit collection.

### User Story 6: Receive Outfit Suggestions

- Owner: Ostap Doroshenko
- Related use case: UC4

As a user, I want the clothing of one type to be ranked by how well it matches the items I have already
selected, so that I can quickly find suitable combinations from my wardrobe.

### User Story 7: Keep My Wardrobe Between Sessions

- Owner: Luiz Molnar
- Related use case: UC3

As a user, I want my clothing, outfits, tags, and their associations to remain available after restarting 
the application so that I do not need to recreate my wardrobe.

---

## Use Cases

### Use Case 1: Add and Manage Clothing
**Owner:** Sarah Zhang

**Primary actor:** User

**Precondition(s):** 
- The application is running and the Wardrobe page has loaded.
- To add clothing, the user has an image available on their device.

**Trigger(s):** 
- The user clicks Add Clothing.
- The user changes the wardrobe search or filters.
- The user clicks Edit on a clothing card.

**Main Success Scenario — Add clothing:**
1. The user clicks Add Clothing.
2. The application opens the Add clothing dialog.
3. The user chooses an image and sees a preview when available.
4. The user enters a name and selects HAT, TOP, BOTTOM, or SHOES.
5. The user optionally selects tags.
6. The user clicks Save.
7. The application validates the input, removes the image background, computes
   the item's style vector, and saves the clothing item with the background-free image.
8. The dialog closes and the wardrobe list refreshes using the current filters.

**Alternative flow — Search and filter:**
1. The user enters a name search and optionally selects a type and tag.
2. The application displays clothing matching all active conditions.
3. The user clears the search and selects All types and All tags to view all clothing.


**Alternative flow — Edit clothing:**
1. The user clicks Edit on a clothing card.
2. The application displays the current name, type, image, and selected tags.
3. The user changes the information and clicks Save changes.
4. The application validates and saves the changes.
5. The dialog closes and the wardrobe refreshes.


**Alternative flow — Delete clothing:**
1. The user clicks Delete in the Edit clothing dialog.
2. The application checks which saved outfits contain the item.
3. The application requests confirmation. If outfits use the item, the confirmation lists them
   and names any outfit that will be deleted because the item is its only piece.
4. The user confirms.
5. The application deletes the clothing, removes it from its outfits, deletes outfits left empty,
   deletes the item's stored image, and refreshes the wardrobe.

**Supporting tag functionality:**
- The user can create a tag through + New tag in the Add or Edit dialog.
- After creating a tag, the user can select it for the clothing item.
- Clothing and outfits share the same tag collection.


**Extensions:**
- Missing or invalid input displays an error.
- An unreadable image must be replaced with a valid image.
- If saving fails, the application displays an error.
- An empty wardrobe displays an invitation to add clothing.
- A filter with no results displays No matching items.
- Cancelling before saving leaves the clothing unchanged. Tags created separately remain saved.
- Cancelling deletion keeps the clothing.
- A saved or edited item may not appear if it does not match the current filters.
- If background removal or image analysis fails (e.g. no clothing is found in the photo, or the API is unavailable), the
  application displays an error and nothing is saved.


**Successful Outcome:** 
- Users can register, find, edit, and delete clothing.
- Searching does not modify stored data.
- Saved data remains available across sessions through UC3.


### Use Case 2: Assemble and Manage Outfits
**Owner:** Lynn Bae

**Primary actor:** User

**Precondition(s):**
- The Outfits page has loaded.
- At least one clothing item is available for successful outfit creation.

**Trigger(s):**
- The user clicks + Create outfit.

**Main Success Scenario:**
1. The application opens the Create outfit dialog.
2. The user enters an outfit name.
3. The application displays saved clothing grouped by type.
4. The user selects clothing to include in the outfit.
5. The user optionally selects tags.
6. The user clicks Save outfit.
7. The outfit is saved and the editor closes.
8. The outfit list refreshes. The new outfit is visible if it matches the active name search.


**Supporting functionality:**
- Edit an outfit’s name, clothing selection, and tags while retaining its ID.
- Delete a saved outfit.
- Search by name and filter by tag, independently or together.
- Create tags shared with the wardrobe.


**Extensions:**
- A blank name or an empty clothing selection displays a validation error.
- Unavailable clothing or tags cause the operation to be rejected.
- If saving fails, the application displays an error.
- Cancelling before saving leaves the outfit unchanged; separately created tags remain saved.
- An edited outfit may disappear from the displayed results if it no longer matches the filters.

**Successful Outcome:** 
- The outfit is saved without removing the original clothing.
- Saved data remains available across sessions through UC3.


### Use Case 3: Restore a Saved Wardrobe
**Owner:** Luiz Molnar

**Primary actor:** User

**Precondition(s):**
- The user has previously saved clothing, outfits, or tags.

**Trigger(s):**
- The user restarts the application.

**Main Success Scenario:**
1. The user opens the application.
2. The application opens the local database.
3. Saved clothing, outfits, and tags are loaded.
4. Their associations are reconstructed.
5. The user continues viewing and managing the saved wardrobe.

**Alternative flow - First use:**
- The application creates the required database structure and starts with an empty wardrobe.

**Extensions:**
- A database initialization or opening failure displays a startup error.
- A database containing embeddings from a different model is rejected.
- A missing image file cannot be displayed even if its database record remains.

**Successful Outcome:**
- Saved wardrobe information and associations remain available across sessions.

**Supporting consistency rules:**
- Repository writes use database transactions.
- Failed writes roll back their database changes.
- Deleting clothing removes its outfit associations and deletes outfits left empty.
- Deleting an outfit preserves its clothing.
- Updates preserve existing clothing and outfit IDs.


### Use Case 4: Suggest Compatible Clothing
**Owner:** Ostap Doroshenko

**Primary actor:** User

**Precondition(s):**
- The user is assembling or editing an outfit.

**Trigger(s):**
- The user requests suggestions for a clothing type.

**Main Success Scenario:**
1. The user selects at least one clothing item in the outfit editor.
2. The user requests suggestions for a different clothing type, such as BOTTOM.
3. The application retrieves all saved clothing of the target type. 
4. The application sends the style vectors of the selected items and the candidates to the compatibility scorer
   (the Wear House API, or local cosine similarity without it), which returns one score per candidate.
5. The application ranks candidates by descending compatibility score. Ties are resolved by name, ignoring case, then by ID. 
6. The application displays the target column in ranked order.
7. The user selects a suggested item or replaces an existing selection.
8. The user may request suggestions for another type or save the outfit through UC2.

**Extensions:**
- Selected items in the target column are excluded from the scoring context but remain candidates in the ranked list.
- No selection outside the target type produces an error requesting a selection first.
- After the selection requirement is satisfied, an empty target column returns an empty list with a message.
- Missing selected items, scorer failures, and invalid scores produce errors.
- Ranking does not automatically select clothing or save an outfit.

**Successful Outcome:** 
- Once UI integration is complete, users can choose clothing from a compatibility-ranked column.

---

## Minimal Viable Product (MVP)

| Team Member      | MVP Use Case                                   | Primary Responsibility                 |
|------------------|------------------------------------------------|----------------------------------------|
| Sarah Zhang      | Use Case 1: Add and Manage Clothing            | Wardrobe UI                            |
| Lynn Bae         | Use Case 2: Assemble and Manage Outfits        | Outfit UI                              |
| Luiz Molnar      | Use Case 3: Restore a Saved Wardrobe           | Data persistence and consistency       |
| Ostap Doroshenko | Use Case 4: Suggest Compatible Clothing        | API integration and outfit suggestions |

---

## Entities

| Entity       | Main Data and Responsibility                                                               |
|--------------|--------------------------------------------------------------------------------------------|
| ClothingItem | id, name, type, imagePath, extractedFeatures, embedding, and tagIds                        |
| ClothingType | Supported categories: HAT, TOP, BOTTOM, SHOES                                              |
| Outfit       | id, name, clothingIds, and tagIds; requires a nonblank name and at least one clothing item |
| Tag          | id and name; shared by clothing and outfits                                                |
| Embedding    | Immutable, normalized numerical vector with dimension and cosine-similarity operations     |

---

## API Usage

**API Name:** Wear House API (an external web API)

**Documentation:** [wearhouse-api repository](https://github.com/doroshtapgh/wearhouse-api)

The application never runs machine-learning models itself. All model work happens on the API server,
and the application talks to it over HTTP through small adapters in `data_access/api`.

| Endpoint | Model | When the application calls it |
|---|---|---|
| `GET /v1/health` | – | Health check (`{"status":"ok"}`, or 503 while models load) |
| `GET /v1/info` | – | Once at startup: reads the embedding model name and vector size |
| `POST /v1/remove-background` | RMBG-1.4 | When clothing is added or its image is replaced. Raw JPEG/PNG/WebP in, transparent PNG cropped to the clothing out |
| `POST /v1/embed` | FashionCLIP | Right after background removal: the cut-out PNG in, a style vector out |
| `POST /v1/score-compatibility` | – (cosine similarity on the vectors) | When the user requests suggestions: selected items and candidates in, one score per candidate out |

**How it is used in the program:**
- Uploaded photos have their background removed immediately; only the transparent PNG is stored.
- Each clothing item stores its style vector (embedding) in the local database.
- Suggestions send the stored vectors to the API, which only scores them; the application sorts the
  whole target column from most to least compatible.
- Errors come back as `{"error":{"code":"...","message":"..."}}`. 4xx messages (e.g. no clothing found
  in the photo) are shown to the user; server errors, timeouts and an unreachable server show a retry message.
- An optional API key is sent in the `X-Api-Key` header.

**Without the API**, the application uses local stand-ins so it can still be developed and tested:
images are converted to PNG without removing the background, style vectors are deterministic fakes,
and compatibility is plain cosine similarity.

**Model licenses:** FashionCLIP is MIT-licensed. RMBG-1.4 is free for non-commercial use only.

---

## Design Diagrams

### UML Class Diagram


### Sequence Diagrams
![img.png](img.png)

---

## How to Run
**Requirements**
- JDK 11 or later; the Maven compilation target is Java 11.
- Maven, installed separately or supplied by the development environment.
- Network access when dependencies must be downloaded.
- A compatible API server when API mode is enabled.

1. Install JDK 11 or later.
2. Open the project in IntelliJ IDEA and load pom.xml as a Maven project.
3. Select the project JDK and reload Maven dependencies.
4. Open src/main/java/app/Main.java and run its main method.

The application opens with the Wardrobe and Outfits tabs.

**Running with the Wear House API**
1. Start the API server (see its repository).
2. In IntelliJ: Run → Edit Configurations → Main → Environment variables, set
   `WEARHOUSE_API_URL=http://localhost:8000` (use the server's address), and
   `WEARHOUSE_API_KEY=...` if the server requires a key.
3. Run `Main`. The window title shows which mode is active.

If `WEARHOUSE_API_URL` is set but the server cannot be reached, the application shows an error and exits.
Leave the variable unset to run with the local stand-ins.

**Switching between local mode and the API:** the database remembers which embedding model created it
and refuses to mix vectors from different models. When switching, delete `data/wardrobe.db` and the
`wardrobe_images/` folder once, then re-add your clothing.

**Running the tests:** `mvn test`. The API tests use an in-process fake server, so no real API is needed.

---

## Notes

**Architecture:** the project follows Clean Architecture: `entity` → `use_case` (interactors and ports)
→ `interface_adapter` (controllers, presenters, view models) → `data_access` and `view`, wired together in
`app/Main`. Use cases depend only on ports (interfaces such as `WardrobeRepository`, `BackgroundRemover`,
`ClothingEmbedder`, `CompatibilityScorer`), so local and API implementations can be swapped without
changing business logic.

**Storage:**
- `data/wardrobe.db`: SQLite database (clothing, embeddings, outfits, tags). Every write is a single transaction.
- `wardrobe_images/`: background-free PNGs. An image is deleted when its clothing is deleted or its picture
  is replaced, and when adding or editing fails after the image was saved.

**Responsiveness:** controllers run every use case on a background thread (`SwingWorker`), so network and
database calls never freeze the window.
