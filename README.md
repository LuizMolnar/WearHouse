# Team Project

Please keep this up-to-date with information about your project throughout the term.

The readme should include information such as:
- a summary of what your application is all about
- a list of the user stories, along with who is responsible for each one
- information about the API(s) that your project uses 
- screenshots or animations demonstrating current functionality

By keeping this README up-to-date,
your team will find it easier to prepare for the final presentation
at the end of the term.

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

The application supports HTTP adapters for image background removal, image embeddings, and compatibility scoring. 
It can also run with local stand-ins when no API URL is configured.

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
- Related use case: UC3

As a user, I want suggestions based on a selected clothing item so that I can discover suitable combinations 
from my wardrobe.

### User Story 7: Keep My Wardrobe Between Sessions

- Owner: Luiz Molnar
- Related use case: UC4

As a user, I want my clothing, outfits, tags, and their associations to remain available after restarting 
the application so that I do not need to recreate my wardrobe.

---

## Use Cases

### Use Case 1: Add and Manage Clothing
**Owner:** Sarah Zhang

**Primary actor:** User

**Precondition:** 
- The application is running and the Wardrobe page has loaded.
- To add clothing, the user has an image available on their device.

**Trigger:** 
- The user clicks Add Clothing.
- The user changes the wardrobe search or filters.
- The user clicks Edit on a clothing card.

**Main success scenario — Add clothing:**
1. The user clicks Add Clothing.
2. The application opens the Add clothing dialog.
3. The user chooses an image and sees a preview when available.
4. The user enters a name and selects HAT, TOP, BOTTOM, or SHOES.
5. The user optionally selects tags.
6. The user clicks Save.
7. The application validates the input and saves the clothing item.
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
2. The application requests confirmation.
3. The user confirms.
4. The application deletes the clothing and refreshes the wardrobe.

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


**Success outcome:** 
- Users can register, find, edit, and delete clothing.
- Searching does not modify stored data.
- Saved data remains available across sessions through UC3.


### Use Case 2: View and Manage Saved Clothing
**Owner:** Lynn Bae

**Primary actor:** User

**Preconditions:**
- The Outfits page has loaded.
- At least one clothing item is available for successful outfit creation.

**Triggers:**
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

**Success Outcomes:** 
- The outfit is saved without removing the original clothing.
- Saved data remains available across sessions through UC3.


### Use Case 3: Restore a Saved Wardrobe
**Owner:** Luiz Molnar

**Primary actor:** User

**Preconditions:**
- The user has previously saved clothing, outfits, or tags.

**Trigger:**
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

**Success Outcome:**
- Saved wardrobe information and associations remain available across sessions.

**Supporting consistency rules:**
- Repository writes use database transactions.
- Failed writes roll back their database changes.
- Deleting clothing removes its outfit associations and deletes outfits left empty.
- Deleting an outfit preserves its clothing.
- Updates preserve existing clothing and outfit IDs.


### Use Case 4: Outfit suggestion
**Owner:** Ostap Doroshenko

**Primary actor:** User

**Preconditions:**
- The user is assembling or editing an outfit.
- At least one selected clothing item belongs to a type other than the target type.

**UI trigger:**
- The user requests suggestions for a clothing type.

**Main Success Scenario:**
1. The user selects at least one clothing item in the outfit editor.
2. The user requests suggestions for a different clothing type, such as BOTTOM.
3. The application retrieves all saved clothing of the target type. 
4. The application calculates each candidate’s compatibility with the selected items outside the target type.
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

**Success outcome:** 
- Once UI integration is complete, users can choose clothing from a compatibility-ranked column.

---

## Minimal Viable Product (MVP)

| Team Member      | MVP Use Case                            | Primary Responsibility                 |
|------------------|-----------------------------------------|----------------------------------------|
| Sarah Zhang      | Use Case 1: Add and Manage Clothing     | Wardrobe UI                            |
| Lynn Bae         | Use Case 2: Assemble and Save an Outfit | Outfit UI                              |
| Luiz Molnar      | Use Case 3: Restore a Saved Wardrobe    | Data persistence and consistency       |
| Ostap Doroshenko | Use Case 4:  Get Outfit Suggestions     | API integration and outfit suggestions |

---

## Entities

| Entity       | Main Data and Responsibility                                                               |
|--------------|--------------------------------------------------------------------------------------------|
| ClothingItem | id, name, type, imagePath, extractedFeatures, embedding, and tagIds                        |
| ClothingType | Supported categories: HAT, TOP, BOTTOM, SHOES                                              |
| Outfit       | id, name, clothingIds, and tagIds; requires a nonblank name and at least one clothing item |
| Tag          | id and name; shared by clothing and outfits                                                |
| Embedding    | Immutable, normalized numerical vector with dimension and cosine-similarity operations     |


### Embedding
***Description:*** Contains immutable style vectors for each piece of clothing.
**Attributes**
- values: float[]

---

## API Usage

**API Name:**

**Documentation:** [Link]

**How it is used in the program:**
- Analyzes clothing images and associated labels.
- Suggests combinations using items in the user's wardrobe.
- Returns clothing item identifiers so the application can display the corresponding saved items.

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

---

## Notes

[Any additional project information.]