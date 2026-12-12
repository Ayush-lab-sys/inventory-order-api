Inventory & Order API

A small REST API for managing products and orders, built with Spring Boot. I made it to practice how backend APIs handle errors, stock and database consistency, since that's what I deal with when troubleshooting integrations at work.

Backend only, no frontend. I tested everything with Postman.

Stack

Java 17, Spring Boot 3, Spring Data JPA, H2 (in-memory), Gradle, Postman

Running it

You need JDK 17. Gradle itself is not needed, the wrapper in the repo downloads it on the first run.

./gradlew bootRun

On Windows Command Prompt use gradlew bootRun instead.

The app starts on http://localhost:8080. The database is in memory, so data resets every time you restart. You can browse it at /h2-console (JDBC URL: jdbc:h2:mem:inventorydb, user sa, empty password).

Endpoints
Method	URL	What it does
POST	/api/products	Create a product
GET	/api/products	List products
GET	/api/products/{id}	Get one product
PUT	/api/products/{id}	Update a product
DELETE	/api/products/{id}	Delete a product
POST	/api/orders	Place an order
GET	/api/orders	List orders
GET	/api/orders/{id}	Get one order
POST	/api/orders/{id}/cancel	Cancel an order and restore stock

Example order:

POST /api/orders
{
  "customerName": "Ravi",
  "items": [
    { "productId": 1, "quantity": 3 },
    { "productId": 2, "quantity": 2 }
  ]
}
Status codes
Code	When
201	Product or order created
204	Product deleted
400	Validation failed, bad JSON, or invalid id format
404	Product or order not found
409	Duplicate SKU, not enough stock, cancelling twice, or deleting a product that has orders
500	Unexpected server error (generic message, details only in logs)

Errors always come back in the same shape, with field-level messages for validation problems:

{
  "timestamp": "...",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": { "price": "price must be greater than 0" }
}
Things I had to think about
Rollback: an order with several items runs in one transaction. If the second item has too little stock, the first item's stock reduction is undone. I tested this by ordering a valid item plus an impossible one and checking that stock didn't change.
Two people buying the last item: I lock the product row while an order is processed (pessimistic lock), so the second order waits and then sees the updated stock. Product ids are locked in sorted order to avoid deadlocks.
Price changes: each order item stores the price at purchase time, so old orders don't change if the product price changes later.
DTOs for orders: I didn't return the entities directly because order and items refer to each other and that breaks the JSON.
Something I ran into

While testing, I sent an order request to the products URL by mistake and got validation errors for name, sku and price, fields I never sent. That told me the request had reached the wrong endpoint. Checking the URL fixed it.

SQL checks

sql/validation-queries.sql has the queries I used to check the data directly in the H2 console, for example:

order totals vs the sum of their items (should return nothing)
stock reconciliation: current stock plus units sold should equal the starting stock
negative stock and duplicate order lines (should return nothing)

I also changed a total by hand to make sure the check actually catches it.

Postman

postman/inventory.postman_collection.json has the requests I used, including the failure cases (duplicate SKU, negative price, bad JSON, insufficient stock).

Not done yet
No automated tests yet, only manual testing in Postman
No pagination
No idempotency key, so a client retrying a timed-out order POST could create two orders
No authentication
