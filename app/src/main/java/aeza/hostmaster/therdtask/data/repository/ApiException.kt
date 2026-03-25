package aeza.hostmaster.therdtask.data.repository

class ApiException(
    val statusCode: Int,
    override val message: String
) : RuntimeException(message)
