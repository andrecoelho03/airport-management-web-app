package pt.iadi.auth.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "users")
class AppUser(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @Column(unique = true, nullable = false)
    val username: String,

    @Column(nullable = true)
    var password: String? = null, // for Oauth (Github)

    @Column(unique = true, nullable = true)
    val oauthId: String? = null, // like GitHub unique user id

    @Column(name = "role", nullable = false)
    var role: String, // PASSENGER, AIRLINE_REP, CHECKIN_AGENT, AIRPORT_ADMIN

    @Column(name = "passenger_id", nullable = true)
    var passengerId: Long? = null, // Virtual Foreign Key (Passenger Micro-Service)

    @Column(name = "airline_id", nullable = true)
    var airlineId: Long? = null  // Virtual Foreign Key (Airline Micro-Service)

)