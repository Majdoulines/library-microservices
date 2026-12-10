import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Doit réserver un exemplaire et retourner le livre avec la disponibilité mise à jour"
    request {
        method PUT()
        url "/api/books/1/reserve"
    }
    response {
        status OK()
        headers {
            contentType applicationJson()
        }
        body(
                id: 1,
                title: "Clean Code",
                availableCopies: 1
        )
    }
}
