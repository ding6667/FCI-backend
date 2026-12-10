package com.fci.omp.service;

import com.fci.common.api.PageResult;
import com.fci.omp.dto.query.ReviewQuery;
import com.fci.omp.dto.cmd.ReviewReplyCmd;
import com.fci.omp.dto.cmd.ReviewSaveCmd;
import com.fci.omp.dto.vo.ReviewVO;

public interface ReviewService {

    PageResult<ReviewVO> page(ReviewQuery query);

    ReviewVO get(Long id);

    Long create(ReviewSaveCmd cmd);

    void reply(Long id, ReviewReplyCmd cmd);

    void delete(Long id);
}