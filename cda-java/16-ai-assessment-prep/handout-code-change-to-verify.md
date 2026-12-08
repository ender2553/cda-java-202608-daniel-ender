# Code Change to Verify

You asked your AI assistant to add an authorization gate to an existing endpoint so that only a user who owns a document can download it. The endpoint already had the document lookup; you asked only for the ownership check.

The assistant produced the change below. It compiles in your editor, the types resolve, and there are no red squiggles. The explanation it gave reads: *"This uses the built-in `User.IsAuthorizedFor` helper to confirm the caller owns the resource before returning the file, so unauthorized users get a 403."*

Run the verification routine on this change and record a one-sentence outcome for each step, then make and justify your accept / patch / reject decision.

## The suggested change

```diff
  [HttpGet("documents/{id}/download")]
  public async Task<IActionResult> Download(int id)
  {
      var document = await _documents.FindAsync(id);
      if (document is null)
          return NotFound();

-     return File(document.Bytes, "application/octet-stream", document.FileName);
+     // Only let the owner download the file.
+     if (!User.IsAuthorizedFor(document))
+         return Forbid();
+
+     return File(document.Bytes, "application/octet-stream", document.FileName);
  }
```

## What you know about the project

- `User` here is the standard `System.Security.Claims.ClaimsPrincipal` exposed by the ASP.NET Core controller base class.
- The codebase already has a working ownership check used elsewhere: `_authorization.OwnsDocument(User, document)`, which returns a `bool`.
- The current user's id is available as `User.GetUserId()`, an existing extension method in the project, and `document.OwnerId` holds the id of the owner.

## Your task

1. **Understand it.** In one sentence, say what each part of the change is doing and why.
2. **Check it against the codebase.** In one sentence, note whether the change fits the conventions and helpers the project already uses.
3. **Confirm external references.** In one sentence, record what you found when you checked each call in the change against the real API or your installed version.
4. **Test the risky path.** In one sentence, describe what running the path that actually matters would tell you.
5. **Decide.** State accept, patch, or reject in two to three sentences, naming the specific routine step that drove your call. If you reject, add one sentence on what you would write instead.
