# WakeVoice Web Companion

A responsive, local-first companion for the WakeVoice Android alarm app.

## Features
- Create, edit, enable, and disable alarms.
- Custom spoken messages and alternate message lines.
- Browser speech voice selection and speed controls.
- Repeat-day selection and local browser storage.
- Voice preview and responsive dashboard.

## Run locally
Open `index.html` in a modern browser, or serve this folder with any static file server.

## Deploy to Render
Create a Render **Static Site** connected to this repository:
- Root Directory: `web`
- Build Command: `echo "WakeVoice web ready"`
- Publish Directory: `.`

Enable auto-deploy from `main` to publish future changes.

## Important alarm limitation
This website is a companion, not a replacement for the Android alarm. Browser timers and notifications are best-effort and cannot guarantee an alarm will fire when the browser or tab is closed, the device sleeps, or the operating system suspends the page. Use the Android app for dependable alarms.

Alarm data is stored locally in the browser using localStorage. There is no account or cloud sync in this first version.
