import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Doit refuser la réservation (409) quand aucun exemplaire n'est disponible"
    request {
        method PUT()
        url "/api/books/2/reserve"
    }
    response {
        status CONFLICT()
        headers {
            contentType applicationJson()
        }
        body(error: "BOOK_UNAVAILABLE")
    }
}
