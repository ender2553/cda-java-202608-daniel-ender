# Run the Routine: Routine Card and Verification Record

**Lesson 5 · Individual exercise** · Use with *Code Change to Verify*

Name: ______________________________________________

## The routine

Run these four steps, in order, every time before you accept AI-generated code. Then make your decision.

| Step | Ask yourself |
|---|---|
| **1. Understand it** | Can I say what each line does and why it's there? |
| **2. Check it against the codebase** | Does it use the helpers and conventions the project already has, or does it bring in its own? (Use the Lesson 3 lines on your checklist card.) |
| **3. Confirm external references** | Does every call, method and parameter actually exist in the real API or the version I have installed? (Use the Lesson 4 lines on your card.) |
| **4. Test the risky path** | Which input or caller would break this, and what happens when I run that case? |
| **Decide** | Accept, patch or reject, and which step showed me why? |

> "It looks right," "it passes" and "the explanation sounds right" aren't outcomes for any of these steps. Write down what you **found**.

## Your verification record

Write one sentence of outcome for each step. Don't leave a step blank.

| Step | What I found (one sentence) |
|---|---|
| **1. Understand it** | &nbsp;&nbsp; |
| **2. Check it against the codebase** | &nbsp;&nbsp; |
| **3. Confirm external references** | &nbsp;&nbsp; |
| **4. Test the risky path** | &nbsp;&nbsp; |

For step 4: if you can't run the code here, write the exact case you'd run, the result you'd expect, and which result would change your decision.

## Decision

**Circle one:** Accept · Patch · Reject

**The step that drove this call:** ______

**Justification (2–3 sentences).** Point to something a reviewer could check for themselves, such as a call that doesn't exist, an unsafe default, or a clash with the codebase. "It seemed off" isn't enough.

<div class="box"></div>

**If you rejected it: what would you write instead? (one sentence, approach only; no code needed)**

<div class="box short"></div>
