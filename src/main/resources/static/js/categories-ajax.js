$(document).ready(function () {
    var currentPage = 0;
    var deleteTargetId = null;
    var formModal = new bootstrap.Modal(document.getElementById('categoryFormModal'));
    var deleteModal = new bootstrap.Modal(document.getElementById('deleteCategoryModal'));

    function loadCategories(page) {
        currentPage = page || 0;
        var keyword = $('#catSearchKeyword').val().trim();
        var size = $('#catPageSize').val();

        $.ajax({
            url: contextPath + '/api/category/page',
            type: 'GET',
            dataType: 'json',
            data: { keyword: keyword, page: currentPage, size: size },
            success: function (res) {
                var data = res.body || {};
                var items = data.content || [];
                if (!items.length && currentPage > 0) {
                    loadCategories(currentPage - 1);
                    return;
                }
                renderTable(items);
                renderPagination(data);
            },
            error: function (xhr) {
                var msg = (xhr.responseJSON && xhr.responseJSON.message) || 'Không thể tải danh sách Category.';
                showToastAlert(msg, 'error');
            }
        });
    }

    function renderTable(items) {
        if (!items.length) {
            $('#categoryTableBody').html('<tr><td colspan="5" class="text-center text-muted py-4">Không tìm thấy danh mục nào.</td></tr>');
            return;
        }
        var rows = items.map(function (c) {
            var imgHtml = c.icon
                ? '<img src="' + resolveUploadUrl(c.icon) + '" alt="' + escapeHtml(c.categoryName) + '" class="thumb-square">'
                : '<span class="badge text-bg-secondary">Chưa có ảnh</span>';
            return '<tr>'
                + '<td class="fw-semibold">#' + c.categoryId + '</td>'
                + '<td>' + imgHtml + '</td>'
                + '<td class="fw-semibold">' + escapeHtml(c.categoryName) + '</td>'
                + '<td class="text-center"><span class="badge text-bg-primary rounded-pill">' + (c.productCount || 0) + '</span></td>'
                + '<td class="text-end">'
                + '<button type="button" class="btn btn-sm btn-outline-warning me-1 btn-edit-cat" '
                + 'data-id="' + c.categoryId + '" data-name="' + escapeHtml(c.categoryName) + '" data-icon="' + escapeHtml(c.icon || '') + '">Sửa</button>'
                + '<button type="button" class="btn btn-sm btn-outline-danger btn-delete-cat" '
                + 'data-id="' + c.categoryId + '" data-name="' + escapeHtml(c.categoryName) + '">Xóa</button>'
                + '</td></tr>';
        }).join('');
        $('#categoryTableBody').html(rows);
    }

    function renderPagination(pageData) {
        var totalElements = pageData.totalElements || 0;
        var totalPages = pageData.totalPages || 0;
        var page = pageData.page || 0;
        $('#categoryPageInfo').text('Tổng cộng ' + totalElements + ' danh mục — Trang ' + (totalPages > 0 ? (page + 1) : 0) + '/' + totalPages);

        if (totalPages <= 1) {
            $('#categoryPagination').empty();
            return;
        }
        var html = '';
        html += '<li class="page-item ' + (page === 0 ? 'disabled' : '') + '">'
            + '<a class="page-link" href="#" data-page="' + (page - 1) + '">&laquo;</a></li>';
        for (var i = 0; i < totalPages; i++) {
            html += '<li class="page-item ' + (i === page ? 'active' : '') + '">'
                + '<a class="page-link" href="#" data-page="' + i + '">' + (i + 1) + '</a></li>';
        }
        html += '<li class="page-item ' + (page >= totalPages - 1 ? 'disabled' : '') + '">'
            + '<a class="page-link" href="#" data-page="' + (page + 1) + '">&raquo;</a></li>';
        $('#categoryPagination').html(html);
    }

    $('#categorySearchForm').on('submit', function (e) {
        e.preventDefault();
        loadCategories(0);
    });

    $('#catPageSize').on('change', function () {
        loadCategories(0);
    });

    $('#btnResetCatSearch').on('click', function () {
        $('#catSearchKeyword').val('');
        $('#catPageSize').val('5');
        loadCategories(0);
    });

    $(document).on('click', '#categoryPagination a.page-link', function (e) {
        e.preventDefault();
        if ($(this).parent().hasClass('disabled') || $(this).parent().hasClass('active')) return;
        loadCategories(Number($(this).data('page')));
    });

    $('#btnOpenCreateCategory').on('click', function () {
        $('#categoryModalTitle').text('Thêm Category mới');
        $('#categoryModalError').addClass('d-none').text('');
        $('#catFormId').val('');
        $('#catFormName').val('');
        $('#catFormIcon').val('');
        $('#catIconHint').text('Hỗ trợ JPG, PNG, WEBP, GIF (tối đa 10MB).');
        $('#catPreviewImg').removeAttr('src');
        $('#catPreviewWrap').addClass('d-none');
        formModal.show();
    });

    $(document).on('click', '.btn-edit-cat', function () {
        var id = $(this).data('id');
        var name = $(this).data('name');
        var icon = $(this).data('icon');

        $('#categoryModalTitle').text('Cập nhật Category #' + id);
        $('#categoryModalError').addClass('d-none').text('');
        $('#catFormId').val(id);
        $('#catFormName').val(name);
        $('#catFormIcon').val('');
        $('#catIconHint').text('Để trống nếu muốn giữ nguyên hình ảnh hiện tại.');
        if (icon) {
            $('#catPreviewImg').attr('src', resolveUploadUrl(icon));
            $('#catPreviewWrap').removeClass('d-none');
        } else {
            $('#catPreviewImg').removeAttr('src');
            $('#catPreviewWrap').addClass('d-none');
        }
        formModal.show();
    });

    $('#catFormIcon').on('change', function () {
        var file = this.files && this.files[0];
        if (file) {
            var reader = new FileReader();
            reader.onload = function (ev) {
                $('#catPreviewImg').attr('src', ev.target.result);
                $('#catPreviewWrap').removeClass('d-none');
            };
            reader.readAsDataURL(file);
        }
    });

    $('#categoryForm').on('submit', function (e) {
        e.preventDefault();
        var id = $('#catFormId').val();
        var isEdit = Boolean(id);
        var formData = new FormData(this);
        if (!isEdit) {
            formData.delete('categoryId');
        }

        $.ajax({
            url: contextPath + (isEdit ? '/api/category/updateCategory' : '/api/category/addCategory'),
            type: isEdit ? 'PUT' : 'POST',
            dataType: 'json',
            data: formData,
            cache: false,
            contentType: false,
            processData: false,
            success: function (res) {
                formModal.hide();
                showToastAlert(res.message || 'Lưu thành công!', 'success');
                loadCategories(isEdit ? currentPage : 0);
            },
            error: function (xhr) {
                var msg = (xhr.responseJSON && xhr.responseJSON.message) || 'Có lỗi xảy ra khi lưu Category.';
                $('#categoryModalError').removeClass('d-none').text(msg);
            }
        });
    });

    $(document).on('click', '.btn-delete-cat', function () {
        deleteTargetId = $(this).data('id');
        $('#deleteCatIdText').text(deleteTargetId);
        $('#deleteCatName').text($(this).data('name'));
        deleteModal.show();
    });

    $('#btnConfirmDeleteCategory').on('click', function () {
        if (!deleteTargetId) return;
        $.ajax({
            url: contextPath + '/api/category/deleteCategory?categoryId=' + encodeURIComponent(deleteTargetId),
            type: 'DELETE',
            dataType: 'json',
            success: function (res) {
                deleteModal.hide();
                showToastAlert(res.message || 'Xóa thành công!', 'success');
                loadCategories(currentPage);
            },
            error: function (xhr) {
                deleteModal.hide();
                var msg = (xhr.responseJSON && xhr.responseJSON.message) || 'Không thể xóa Category.';
                showToastAlert(msg, 'error');
            }
        });
    });

    loadCategories(0);
});
