package aeza.hostmaster.therdtask.server.service

import aeza.hostmaster.therdtask.server.data.CategoryRepository
import aeza.hostmaster.therdtask.server.exceptions.NotFoundException
import aeza.hostmaster.therdtask.server.exceptions.ValidationException
import aeza.hostmaster.therdtask.server.model.CategoryCreateRequest
import aeza.hostmaster.therdtask.server.model.CategoryResponse
import aeza.hostmaster.therdtask.server.model.CategoryUpdateRequest

class CategoryService(private val categoryRepository: CategoryRepository) {
    fun getCategories(userId: Long): List<CategoryResponse> {
        return categoryRepository.getAllByUserId(userId).map { it.toResponse() }
    }

    fun getCategory(userId: Long, categoryId: Long): CategoryResponse {
        val category = categoryRepository.findByIdForUser(categoryId, userId)
            ?: throw NotFoundException("Category with id $categoryId not found")
        return category.toResponse()
    }

    fun createCategory(userId: Long, request: CategoryCreateRequest): CategoryResponse {
        val normalizedName = normalizeName(request.name)
        val created = categoryRepository.create(userId, normalizedName)
        return created.toResponse()
    }

    fun updateCategory(userId: Long, categoryId: Long, request: CategoryUpdateRequest): CategoryResponse {
        val normalizedName = normalizeName(request.name)
        val updated = categoryRepository.update(categoryId, userId, normalizedName)
            ?: throw NotFoundException("Category with id $categoryId not found")
        return updated.toResponse()
    }

    fun deleteCategory(userId: Long, categoryId: Long) {
        val deleted = categoryRepository.delete(categoryId, userId)
        if (!deleted) {
            throw NotFoundException("Category with id $categoryId not found")
        }
    }

    private fun normalizeName(raw: String): String {
        val normalized = raw.trim()
        if (normalized.length !in 2..128) {
            throw ValidationException("Category name must be between 2 and 128 characters")
        }
        return normalized
    }
}

private fun aeza.hostmaster.therdtask.server.model.Category.toResponse(): CategoryResponse {
    return CategoryResponse(
        id = id,
        name = name
    )
}
