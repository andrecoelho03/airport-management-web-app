package pt.iadi.airline.service

import org.springframework.stereotype.Service
import pt.iadi.airline.dto.AircraftTypeResponse
import pt.iadi.airline.dto.AirlineResponse
import pt.iadi.airline.repository.AircraftTypeRepository
import pt.iadi.airline.repository.AirlineRepository

@Service
class AirlineService(
    private val airlineRepository: AirlineRepository,
    private val aircraftTypeRepository: AircraftTypeRepository
) {
    fun getAirlineById(id: Long): AirlineResponse {
        val airline = airlineRepository.findById(id).orElseThrow {
            NoSuchElementException("Airline ID $id not found")
        }
        return AirlineResponse(
            id = airline.id,
            name = airline.name,
            iataCode = airline.iataCode
        )
    }

    fun getAircraftTypeById(airlineId: Long, typeId: Long): AircraftTypeResponse {
        airlineRepository.findById(airlineId).orElseThrow {
            NoSuchElementException("Airline ID $airlineId not found")
        }
        val type = aircraftTypeRepository.findById(typeId).orElseThrow{
            NoSuchElementException("Aircraft Type ID $typeId not found")
        }

        if (airlineId != type.airline.id){
            throw NoSuchElementException("Aircraft Type ID $typeId not found for Airline ID $airlineId")
        }
        return AircraftTypeResponse(
            id = type.id,
            model = type.model,
            airlineId = type.airline.id)
    }
}
