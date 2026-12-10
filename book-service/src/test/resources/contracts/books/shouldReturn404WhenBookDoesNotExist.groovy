import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Doit retourner 404 si le livre n'existe pas"
    request {
        method GET()
        url "/api/books/99"
    }
    response {
        status NOT_FOUND()
        headers {
            contentType applicationJson()
        }
        body(error: "BOOK_NOT_FOUND")
    }
}
