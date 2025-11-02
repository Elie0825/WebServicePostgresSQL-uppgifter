package com.example.webservicepostgressql.controller

import com.example.webservicepostgressql.model.User
import com.example.webservicepostgressql.repository.UserRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/users")
class UserController(
    private val userRepository: UserRepository
) {

    // GET /api/users
    // 200 OK med lista
    // 204 No Content om tom lista
    @GetMapping
    fun getAllUsers(): ResponseEntity<List<User>> {
        val users = userRepository.findAll()
        return if (users.isEmpty()) {
            ResponseEntity.noContent().build()
        } else {
            ResponseEntity.ok(users)
        }
    }

    // GET /api/users/{id}
    // 200 OK om hittad
    // 404 Not Found annars
    @GetMapping("/{id}")
    fun getUserById(@PathVariable id: Long): ResponseEntity<Any> {
        val user = userRepository.findById(id)
        return if (user.isPresent) {
            ResponseEntity.ok(user.get())
        } else {
            ResponseEntity.status(404).body("User with id $id not found")
        }
    }

    // GET /api/users/by-username?username=foo
    // 200 OK om hittad
    // 404 Not Found annars
    @GetMapping("/by-username")
    fun getUserByUsername(@RequestParam username: String): ResponseEntity<Any> {
        val user = userRepository.findByUsername(username)
        return if (user != null) {
            ResponseEntity.ok(user)
        } else {
            ResponseEntity.status(404).body("User with username '$username' not found")
        }
    }

    // GET /api/users/exists?username=foo
    // 200 OK true/false
    @GetMapping("/exists")
    fun checkUsernameExists(@RequestParam username: String): ResponseEntity<Boolean> {
        val exists = userRepository.existsByUsername(username)
        return ResponseEntity.ok(exists)
    }

    // POST /api/users
    // 201 Created vid lyckad skapning
    // 409 Conflict om username redan finns
    @PostMapping
    fun createUser(@RequestBody body: CreateUserRequest): ResponseEntity<Any> {
        if (body.username.isBlank()) {
            return ResponseEntity.badRequest().body("username cannot be blank")
        }
        if (body.password.isBlank()) {
            return ResponseEntity.badRequest().body("password cannot be blank")
        }
        if (userRepository.existsByUsername(body.username)) {
            return ResponseEntity.status(409)
                .body("Username '${body.username}' is already taken")
        }

        val saved = userRepository.save(
            User(
                username = body.username,
                password = body.password,
                enabled = body.enabled
            )
        )

        return ResponseEntity.status(201).body(saved)
    }

    // PUT /api/users/{id}
    // krav från Uppgift #6:
    // 404 om ID inte finns
    // 400 om username/password saknas eller är ogiltigt
    // 200 OK med uppdaterad user
    @PutMapping("/{id}")
    fun updateUser(
        @PathVariable id: Long,
        @RequestBody body: UpdateUserRequest
    ): ResponseEntity<Any> {

        val existing = userRepository.findById(id)
        if (existing.isEmpty) {
            return ResponseEntity.status(404).body("User with id $id not found")
        }

        // om vi inte får något att uppdatera → 400
        if (body.username == null && body.password == null && body.enabled == null) {
            return ResponseEntity.badRequest().body("No fields provided to update")
        }

        // om användarnamn skickas men är tomt → 400
        if (body.username != null && body.username.isBlank()) {
            return ResponseEntity.badRequest().body("username cannot be blank")
        }

        // om lösen skickas men är tomt → 400
        if (body.password != null && body.password.isBlank()) {
            return ResponseEntity.badRequest().body("password cannot be blank")
        }

        val oldUser = existing.get()

        // kontroll av krock med annan username
        if (body.username != null &&
            body.username != oldUser.username &&
            userRepository.existsByUsername(body.username)
        ) {
            return ResponseEntity.status(409)
                .body("Username '${body.username}' is already taken")
        }

        // uppdatera fälten
        oldUser.username = body.username ?: oldUser.username
        oldUser.password = body.password ?: oldUser.password
        oldUser.enabled = body.enabled ?: oldUser.enabled

        val saved = userRepository.save(oldUser)
        return ResponseEntity.ok(saved)
    }

    // DELETE /api/users/{id}
    // 204 No Content vid radering
    // 404 Not Found om ID saknas
    @DeleteMapping("/{id}")
    fun deleteUser(@PathVariable id: Long): ResponseEntity<Any> {
        if (!userRepository.existsById(id)) {
            return ResponseEntity.status(404).body("User with id $id not found")
        }

        userRepository.deleteById(id)
        return ResponseEntity.noContent().build()
    }
}
/*------*/