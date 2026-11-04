package com.zby.service.imp;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.mapper.OperationLogMapper;
import com.zby.model.pojo.OperationLog;
import com.zby.service.OperationLogService;
import org.springframework.stereotype.Service;

@Service
public class OperationLogServiceImp extends ServiceImpl<OperationLogMapper, OperationLog> implements OperationLogService {
}
