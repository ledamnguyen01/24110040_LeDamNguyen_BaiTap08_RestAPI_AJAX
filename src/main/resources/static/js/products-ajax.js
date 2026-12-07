$(document).ready(function () {
    var currentPage = 0;
    var deleteTargetId = null;
    var formModal = new bootstrap.Modal(document.getElementById('productFormModal'));
    var deleteModal = new bootstrap.Modal(document.getElementById('deleteProductModal'));

    function loadCategoryDropdowns() {
        $.ajax({
            url: contextPath + '/api/category',
            type: 'GET',
            dataType: 'json',
            success: function (res) {
                var list = res.body || [];
                var filterOpts = '<option value="">-- Tất cả danh mục --</option>';
                var formOpts = '';
                list.forEach(function (c) {
                    filterOpts += '<option value="' + c.categoryId + '">' + escapeHtml(c.categoryName) + '</option>';
                    formOpts += '<option value="' + c.categoryId + '">' + escapeHtml(c.categoryName) + '</option>';
                });
                $('#prodFilterCategory').html(filterOpts);
                $('#prodFormCategory').html(formOpts);
            }
        });
    }

    function loadProducts(page) {
        currentPage = page || 0;
        var keyword = $('#prodSearchKeyword').val().trim();
        var categoryId = $('#prodFilterCategory').val();
        var size = $('#prodPageSize').val();

        var params = { page: currentPage, size: size, sortBy: 'productId', sortDir: 'desc' };
        if (keyword) params.keyword = keyword;
        if (categoryId) params.categoryId = categoryId;

        $.ajax({
            url: contextPath + '/api/product/page',
            type: 'GET',
            dataType: 'json',
            data: params,
            success: function (res) {
                var data = res.body || {};
                var items = data.content || [];
                if (!items.length && currentPage > 0) {
                    loadProducts(currentPage - 1);
                    return;
                }
                renderTable(items);
                renderPagination(data);
            },
            error: function (xhr) {
                var msg = (xhr.responseJSON && xhr.responseJSON.message) || 'Không thể tải danh sách sản phẩm.';
                showToastAlert(msg, 'error');
            }
        });
    }

    function renderTable(items) {
        if (!items.length) {
            $('#productTableBody').html('<tr><td colspan="8" class="text-center text-muted py-4">Không tìm thấy sản phẩm nào.</td></tr>');
            return;
        }
        var rows = items.map(function (p) {
            var imgHtml = p.images
                ? '<img src="' + resolveUploadUrl(p.images) + '" alt="' + escapeHtml(p.productName) + '" class="thumb-square">'
                : '<span class="badge text-bg-secondary">Chưa có ảnh</span>';
            var statusBadge = Number(p.status) === 1
                ? '<span class="badge text-bg-success">Đang bán</span>'
                : '<span class="badge text-bg-secondary">Ngừng bán</span>';
            return '<tr>'
                + '<td class="fw-semibold">#' + p.productId + '</td>'
                + '<td>' + imgHtml + '</td>'
                + '<td><div class="fw-semibold">' + escapeHtml(p.productName) + '</div>'
                + '<small class="text-muted">' + escapeHtml(p.description) + '</small></td>'
                + '<td><span class="badge text-bg-light border text-dark">' + escapeHtml(p.categoryName || 'N/A') + '</span></td>'
                + '<td class="text-end"><div class="fw-bold text-primary">' + formatVnd(p.unitPrice) + '</div>'
                + (p.discount > 0 ? '<small class="text-danger">-' + p.discount + '%</small>' : '') + '</td>'
                + '<td class="text-center">' + p.quantity + '</td>'
                + '<td class="text-center">' + statusBadge + '</td>'
                + '<td class="text-end">'
                + '<button type="button" class="btn btn-sm btn-outline-warning me-1 btn-edit-prod" data-id="' + p.productId + '">Sửa</button>'
                + '<button type="button" class="btn btn-sm btn-outline-danger btn-delete-prod" data-id="' + p.productId + '" data-name="' + escapeHtml(p.productName) + '">Xóa</button>'
                + '</td></tr>';
        }).join('');
        $('#productTableBody').html(rows);
    }

    function renderPagination(pageData) {
        var totalElements = pageData.totalElements || 0;
        var totalPages = pageData.totalPages || 0;
        var page = pageData.page || 0;
        $('#productPageInfo').text('Tổng cộng ' + totalElements + ' sản phẩm — Trang ' + (totalPages > 0 ? (page + 1) : 0) + '/' + totalPages);

        if (totalPages <= 1) {
            $('#productPagination').empty();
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
        $('#productPagination').html(html);
    }

    $('#productSearchForm').on('submit', function (e) {
        e.preventDefault();
        loadProducts(0);
    });

    $('#prodFilterCategory, #prodPageSize').on('change', function () {
        loadProducts(0);
    });

    $('#btnResetProdSearch').on('click', function () {
        $('#prodSearchKeyword').val('');
        $('#prodFilterCategory').val('');
        $('#prodPageSize').val('5');
        loadProducts(0);
    });

    $(document).on('click', '#productPagination a.page-link', function (e) {
        e.preventDefault();
        if ($(this).parent().hasClass('disabled') || $(this).parent().hasClass('active')) return;
        loadProducts(Number($(this).data('page')));
    });

    $('#btnOpenCreateProduct').on('click', function () {
        $('#productModalTitle').text('Thêm Product mới');
        $('#productModalError').addClass('d-none').text('');
        $('#productForm')[0].reset();
        $('#prodFormId').val('');
        $('#prodFormDiscount').val('0');
        $('#prodFormStatus').val('1');
        $('#prodImageHint').text('Hỗ trợ JPG, PNG, WEBP, GIF (tối đa 10MB).');
        $('#prodPreviewImg').removeAttr('src');
        $('#prodPreviewWrap').addClass('d-none');
        formModal.show();
    });

    $(document).on('click', '.btn-edit-prod', function () {
        var id = $(this).data('id');
        $.ajax({
            url: contextPath + '/api/product/' + id,
            type: 'GET',
            dataType: 'json',
            success: function (res) {
                var p = res.body;
                $('#productModalTitle').text('Cập nhật Product #' + p.productId);
                $('#productModalError').addClass('d-none').text('');
                $('#prodFormId').val(p.productId);
                $('#prodFormName').val(p.productName);
                $('#prodFormCategory').val(p.categoryId);
                $('#prodFormPrice').val(p.unitPrice);
                $('#prodFormQuantity').val(p.quantity);
                $('#prodFormDiscount').val(p.discount);
                $('#prodFormStatus').val(String(p.status));
                $('#prodFormDesc').val(p.description);
                $('#prodFormImage').val('');
                $('#prodImageHint').text('Để trống nếu muốn giữ nguyên ảnh hiện tại.');
                if (p.images) {
                    $('#prodPreviewImg').attr('src', resolveUploadUrl(p.images));
                    $('#prodPreviewWrap').removeClass('d-none');
                } else {
                    $('#prodPreviewImg').removeAttr('src');
                    $('#prodPreviewWrap').addClass('d-none');
                }
                formModal.show();
            },
            error: function (xhr) {
                var msg = (xhr.responseJSON && xhr.responseJSON.message) || 'Không tìm thấy sản phẩm.';
                showToastAlert(msg, 'error');
            }
        });
    });

    $('#prodFormImage').on('change', function () {
        var file = this.files && this.files[0];
        if (file) {
            var reader = new FileReader();
            reader.onload = function (ev) {
                $('#prodPreviewImg').attr('src', ev.target.result);
                $('#prodPreviewWrap').removeClass('d-none');
            };
            reader.readAsDataURL(file);
        }
    });

    $('#productForm').on('submit', function (e) {
        e.preventDefault();
        var id = $('#prodFormId').val();
        var isEdit = Boolean(id);
        var formData = new FormData(this);
        if (!isEdit) {
            formData.delete('productId');
        }

        $.ajax({
            url: contextPath + (isEdit ? '/api/product/updateProduct' : '/api/product/addProduct'),
            type: isEdit ? 'PUT' : 'POST',
            dataType: 'json',
            data: formData,
            cache: false,
            contentType: false,
            processData: false,
            success: function (res) {
                formModal.hide();
                showToastAlert(res.message || 'Lưu sản phẩm thành công!', 'success');
                loadProducts(isEdit ? currentPage : 0);
            },
            error: function (xhr) {
                var msg = (xhr.responseJSON && xhr.responseJSON.message) || 'Có lỗi xảy ra khi lưu sản phẩm.';
                $('#productModalError').removeClass('d-none').text(msg);
            }
        });
    });

    $(document).on('click', '.btn-delete-prod', function () {
        deleteTargetId = $(this).data('id');
        $('#deleteProdIdText').text(deleteTargetId);
        $('#deleteProdName').text($(this).data('name'));
        deleteModal.show();
    });

    $('#btnConfirmDeleteProduct').on('click', function () {
        if (!deleteTargetId) return;
        $.ajax({
            url: contextPath + '/api/product/deleteProduct?productId=' + encodeURIComponent(deleteTargetId),
            type: 'DELETE',
            dataType: 'json',
            success: function (res) {
                deleteModal.hide();
                showToastAlert(res.message || 'Xóa sản phẩm thành công!', 'success');
                loadProducts(currentPage);
            },
            error: function (xhr) {
                deleteModal.hide();
                var msg = (xhr.responseJSON && xhr.responseJSON.message) || 'Không thể xóa sản phẩm.';
                showToastAlert(msg, 'error');
            }
        });
    });

    loadCategoryDropdowns();
    loadProducts(0);
});
