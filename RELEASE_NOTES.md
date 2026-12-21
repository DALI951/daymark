## Fixes & Improvements
- **Reset Today's Check-Ins on Tracking Mode Change**: Switching a challenge's tracking mode (e.g. Tick -> Phone Usage) now automatically resets today's check-ins and recalculates points cleanly
- **Strict Automatic Phone Usage Mode**: Manual check-ins and uncheck actions are completely disabled for Phone Usage challenges on both Android and Web — screen time is read automatically from your phone
- **Instant Phone Usage Permission Prompts**: Selecting Phone Usage while editing a challenge, opening a Phone Usage challenge, or viewing the Challenges tab now immediately prompts you to grant Android Usage Access permission
- **Backend Tracking Mode Persistence**: Fixed tracking mode updates on the challenge edit endpoint so switching to Phone Usage saves reliably without reverting to Tick
