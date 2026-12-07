# Local Event Finder

An Android app for discovering, saving and booking local events around Johannesburg.
Built by the group "Chaos Crew" for Android development and Database Fundamentals coursework at the University of the Witwatersrand.

## Features
- Account registration, login, password reset and account deletion
- Browse events and view details (category, location, date and time)
- Book tickets with a confirmation step, and view your bookings
- Save events for later
- Event reminder notifications that keep working after the phone restarts
- Profile and preference settings
- Admin screen for adding and managing events

## My contribution
- **Ticket booking system (end to end):** designed the `bookings` table in PostgreSQL, wrote the `book_event.php` endpoint (PDO), and built the booking confirmation dialog, the My Bookings screen (`MyBookingsActivity`) and the "You're Going!" badge on booked events
- **Event card redesign:** rebuilt the home feed cards with CardView, a coloured accent bar, a category badge and date/time display
- **Admin event form:** replaced the form built in Java code with an XML layout using Material text fields, and changed the category field to a dropdown of 17 preset categories matching the user preference filters
- **Home screen:** reorganised the main actions (Tickets, Saved, Prefs, Profile)
- **Database design:** worked on the four-table schema (users, events, bookings, saved_events) in Third Normal Form, including the ERD, views, functions and triggers, and wrote the database design report
- **Test data:** loaded 35+ sample South African events into the database
- **Debugging:** fixed backend issues, including mismatched database connection code and PostgreSQL vs MySQL syntax errors
- **Demo:** wrote the script for the project demo video

## Built with
- Java, Android Studio and Material Design components
- OkHttp for network requests
- PHP (PDO) backend and PostgreSQL database hosted on the Wits server

## Screenshots
<img width="197" height="396" alt="Screenshot 2026-12-08 012847" src="https://github.com/user-attachments/assets/c17536f7-dd65-42f7-9370-64a2e2e0befb" />
<img width="194" height="389" alt="Screenshot 2026-12-08 012722" src="https://github.com/user-attachments/assets/36ab3a90-2037-4927-8ef5-f89ce97ffc80" />
<img width="196" height="394" alt="Screenshot 2026-12-08 012553" src="https://github.com/user-attachments/assets/850a3c85-695b-43a5-975c-9727a799597a" />
<img width="196" height="401" alt="Screenshot 2026-12-08 013022" src="https://github.com/user-attachments/assets/d845c873-6e11-4d2c-9827-aac8f9bfe247" />


## How to run
1. Clone this repository and open it in Android Studio.
2. Let Gradle sync, then run it on an emulator or an Android phone.

Note: the app connects to a Wits-hosted server, so some features may not work outside the university network.
