# AEROVANT AI Tools — Static Website (`web/`)

Yeh ready-made Chrome website folder hai (`index.html`, `styles.css`, `app.js`). Isme koi build step ya server setup required nahi hai — aap project ZIP export karke seedha upload aur live kar sakte hain.

## Deploy Kaise Karein (3 Aasaan Tarike)

### Option 1: Netlify Drop (Sabse Aasaan — 30 Seconds)
1. AI Studio se project **Export as ZIP** karein aur unzip karein.
2. Chrome me [https://app.netlify.com/drop](https://app.netlify.com/drop) kholein.
3. Sirf `web/` folder ko drag & drop kar dein — turant live HTTPS link mil jayega!

### Option 2: Vercel
1. Project unzip karke `web/` folder ko GitHub repo me push karein ya Vercel CLI chalayein:
   ```bash
   npx vercel ./web
   ```
2. Turant live Chrome URL mil jayega.

### Option 3: Firebase Hosting
1. `web/` folder ke andar terminal open karein:
   ```bash
   npm install -g firebase-tools
   firebase login
   firebase init hosting
   ```
   - Public directory me `.` (current `web` folder) select karein.
2. Deploy karein:
   ```bash
   firebase deploy --only hosting
   ```
