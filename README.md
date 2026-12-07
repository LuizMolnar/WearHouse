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

Wear House helps users organize their clothing and create reusable outfits.

Users can register clothing with images, names, types, and optional tags. 
They can search and manage their wardrobe, combine saved clothing into outfits, 
and organize outfits using names and tags.

Clothing, outfits, and tags are stored locally so that users can continue using their wardrobe after restarting 
the application.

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

### User Story 5: Manage Saved Outfits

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
- Saved changes remain available across sessions through UC4.


### Use Case 2: View and Manage Saved Clothing
**Owner:** Lynn Bae

**Primary actor:** User

**Preconditions:**
- The Outfits page has loaded.
- The user has at least one saved clothing item for a successful creation.

**Trippers:**
- The user clicks + Create outfit.

**Main Success Scenario:**
1. The application opens the Create outfit dialog.
2. The user enters an outfit name.
3. The application displays saved clothing grouped by type.
4. The user selects clothing to include in the outfit.
5. The user optionally selects tags.
6. The user clicks Save outfit.
7. The application validates the name and selected items.
8. The application saves the outfit and displays it in the outfit list. the item and wardrobe display.


**Supporting functionality:**
- Edit an outfit’s name, clothing selection, and tags while preserving its ID.
- Delete a saved outfit.
- Search outfits by name.
- Filter outfits by a selected tag.
- Create tags and assign them to outfits.


**Extensions:**
- A blank name or an empty clothing selection displays a validation error.
- If a selected clothing item or tag is no longer available, the operation is rejected.
- If saving fails, the application displays an error.
- Cancelling before saving creates no outfit. Separately created tags remain saved.

**Success Outcomes:** 
- An outfit containing the selected clothing is saved.
- The original clothing remains in the wardrobe.
- Saved outfits remain available across sessions through UC4.


### Use Case 3: Restore a Saved Wardrobe
**Owner:** Luiz Molnar

**Primary actor:** User

**Preconditions:**
- The user has at least one saved clothing item.

**Main Success Scenario:**
1. The user selects "Create Outfit."
2. The application displays the user's saved clothing items.
3. The user selects items to include in the outfit.
4. The application displays the selected items together. 
5. The user selects "Save Outfit."
6. The application validates the input and saves the outfit. 
7. The application displays the saved outfit.

**Extensions:**
- If no clothing items are available, the application prompts
  the user to add clothing first.
- If no items are selected or the outfit name is missing,
  the application displays a validation error.
- If saving fails, the application displays an error
  and allows the user to retry.
- If the user cancels, no outfit is saved.

**Success Outcome:**
- An outfit containing the selected clothing
  items is saved.
- The original clothing items remain in the wardrobe.

### Use Case 4: Outfit suggestion
**Owner:** Ostap Doroshenko

**Primary actor:** User

**Preconditions:**
- The user has saved clothing items that have clear and front facing images
- The Image Model API is configured and network access is available
- The user has selected "Create Outfit"

**Main Success Scenario:**
1. The application displays the user's saved clothing items.
2. The user selects an item to include in the outfit.
3. The user selects "Suggest Clothing" for a type of clothing. 
4. The application sends the relevant clothing images and
   associated information to the Image Model API. 
5. The API returns a list of suggested clothing items. 
6. The application validates that the suggested items exist
   in the user's wardrobe.
6. The application displays the suggested clothes. 
7. The user selects which suggestion to accept.
8. The user can repeat the outfit suggesting flow from step 3 onwards.
9. The user may choose to save the outfit through the outfit-saving 
flow described in UC3.

**Extensions:**
- If the wardrobe is empty, the application prompts the user
  to add clothing first.
- If the API is unavailable or the request times out,
  the application displays an error and allows a retry.
- If the API response is invalid or refers to unavailable
  clothing items, the application displays a message that
  no valid suggestion could be generated.

**Success outcome:** The user is able to create an outfit using suggested clothing pieces,
which the application displays.

---

## Minimal Viable Product (MVP)

| Team Member | MVP Use Case | Minimum Deliverable |
|-------------|--------------|---------------------|
| Sarah Zhang | Use Case 1: Add and Manage Clothing | Register clothing with an image, name, and type, and display saved clothing in the wardrobe.  |
| Lynn Bae | Use Case 2: Assemble and Save an Outfit | Select saved clothing, enter a name, and save and display an outfit.  |
| Luiz Molnar | Use Case 3: Restore a Saved Wardrobe | Save and reload clothing, outfits, tags, and their associations across sessions. |
| Ostap Doroshenko | Use Case 4:  Get Outfit Suggestions| Integrate the API and display suggestions based on selected clothing. This work is in development. |

---

## Entities

### ClothingItem
**Description:** Contains information about individual pieces of clothing uploaded by the user.
**Attributes**
- id: String 
- name: String 
- imagePath: String 
- type: ClothingType 
- extractedFeatures: List<String>
- tags: List<Tags>

### Outfit
**Description:** Contains information about which clothes the user has paired together.
**Attributes**
- id: String
- name: String
- clothingIds: List<String>
- tags: List<Tags>

### Tags
***Description:*** Contains information about the type/style of clothes or outfit.
**Attributes**
- id: String
- name: String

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

1. Run Main
2. Press "Add clothing" on the wardrobe page.
3. Fill in the fields and select an image from user's computer.
4. User can create tags to add to the clothing item. 
5. Save changes and repeat as many times as needed to fill the wardrobe to user's choosing 
6. User can press "Edit" to edit fields or delete the clothes.
7. Switch to wardrobe page.
8. Press "Create outfit" and fill in the fields
9. Press "Suggest outfit" after selecting at least one clothing item.
10. Save the outfit

---

## Current functionality

[Video of running the program for UC1]

[Video of running the program for UC2]

[Video of running the program for UC3]

[Video of running the program for UC4]

---

## Notes

[Any additional project information.]