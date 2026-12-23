## Web App Cache Fix & Checklist Check-In
- **Fixed Stale Cache Bug**: Added `.htaccess` (`Cache-Control: no-cache, must-revalidate` for HTML/CSS/JS/webmanifest), versioned asset URLs (`?v=1.7.5`), and updated `sw.js` (`daymark-pwa-v7` with `cache: 'no-cache'` and `updateViaCache: 'none'`) so browsers and installed PWAs always load the latest build immediately.
- **Interactive Checklist & Count Check-Ins**: Clicking a checklist habit's check button now opens a live step-by-step checklist modal (with Check All / Uncheck All and instant sync); count habits open a `−` / `+` counter modal.
- **Version Display**: Updated web app Settings version label to `1.7.5`.
