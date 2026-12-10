import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Doit retourner un livre existant à partir de son identifiant"
    request {
        method GET()
        url "/api/books/1"
    }
    response {
        status OK()
        headers {
            contentType applicationJson()
        }
        body(
                id: 1,
                title: "Clean Code",
                author: "Robert C. Martin",
                isbn: "9780132350884",
                category: "Informatique",
                totalCopies: 3,
                availableCopies: 2
        )
    }
}
