package com.campusfood.user.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusfood.user.entity.AccountJournal;
import org.apache.ibatis.annotations.Mapper;

/** account_journal 表数据访问接口。 */
@Mapper
public interface AccountJournalMapper extends BaseMapper<AccountJournal> {
}
