# Suggested Git Commit Plan

This is a logical initial-import plan for a new repository. It organizes the code into understandable feature commits; it is not meant to fabricate a historical timeline.

```text
1. chore: initialize Max Salon project repository
2. feat: add Spring Boot and MySQL backend foundation
3. feat: model services staff schedules and appointments
4. feat: implement availability and booking workflow
5. feat: add admin authentication and session management
6. feat: implement service and staff administration APIs
7. feat: build responsive public salon website
8. feat: add availability-aware appointment booking UI
9. feat: add booking lookup and status tracking
10. feat: build admin dashboard and appointment workflow
11. feat: add service and staff management interfaces
12. docs: add product spec testing and business discovery notes
```

Before the final push, run `git status --ignored` and make sure secrets, `node_modules`, `dist` and `target` are not tracked.
