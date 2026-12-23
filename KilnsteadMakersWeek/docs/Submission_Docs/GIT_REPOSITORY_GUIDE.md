# Private Git Repository Structure & Tagging Guide

- **Learner ID:** `UE-Edu-0001`
- **Status:** Guide only — **no Git repository or tags have been created yet.**

---

## 1. Recommended Single Repository Location

Place **one private Git repository** at the parent portfolio folder so all six independent Android Studio projects and all documentation live together cleanly:

```text
C:\Users\nandana\AndroidStudioProjects\
├── .gitignore                 <-- Root ignore file (excludes local.properties, build/, .gradle/, .idea/, caches)
├── KilnsteadMakersWeek\       <-- Main application (+ docs/ containing Task 3 reports, evidence & Submission_Docs/)
├── KilnsteadLayoutLab\        <-- P1 – Layout Lab
├── KilnsteadLifecycleLogger\  <-- P2 – Lifecycle Logger
├── KilnsteadJsonReader\       <-- P3 – JSON Reader
├── KilnsteadSplashScreen\     <-- P4 – Splash Screen
└── KilnsteadTimer\            <-- P6 – Timer
```

> **Security Check Before First Commit:** Never commit `local.properties`, API keys, keystores (`*.jks`, `*.keystore`), passwords, `.gradle/`, `.idea/`, `build/`, or temporary `~$*.docx` Word lock files.

---

## 2. Recommended Root `.gitignore`

```gitignore
# Local machine & SDK paths
local.properties
*.jks
*.keystore

# Gradle & Android Studio caches/builds
.gradle/
.idea/
**/build/
captures/
.externalNativeBuild/
.cxx/

# OS & Office temp files
.DS_Store
Thumbs.db
~$*.docx
~$*.xlsx
~$*.pptx
```

---

## 3. Commands to Initialize & Tag (Run Manually After Reviewing Contents)

```powershell
Set-Location 'C:\Users\nandana\AndroidStudioProjects'

git init
git status   # Confirm NO local.properties, build/, .gradle/, .idea/, or secrets appear!

git add .
git commit -m "Assignment 07 submission: Kilnstead Makers Week and mini-apps (UE-Edu-0001)"

# Create required milestone tags only after confirming each task's contents:
git tag -a task1 -m "Task 1 milestone: P1 Layout Lab & P2 Lifecycle Logger"
git tag -a task2 -m "Task 2 milestone: KilnsteadMakersWeek core app"
git tag -a task3 -m "Task 3 milestone: Testing, Lint, Landscape/Tablet evidence & reports"

# Connect to your PRIVATE remote repository and push
git remote add origin <YOUR_PRIVATE_GITHUB_OR_GITLAB_URL>
git branch -M main
git push -u origin main --tags
```

