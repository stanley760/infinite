package io.adana.infinite.common.web.injector;

import com.baomidou.mybatisplus.core.injector.AbstractMethod;
import com.baomidou.mybatisplus.core.injector.DefaultSqlInjector;
import com.baomidou.mybatisplus.core.injector.methods.Insert;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import io.adana.infinite.common.web.orm.InsertBatch;

import java.util.List;

/**
 * @author sakura
 */
public class DefinedSqlInjector extends DefaultSqlInjector {

    @Override
    public List<AbstractMethod> getMethodList(Class<?> mapperClass, TableInfo tableInfo) {
        List<AbstractMethod> methodList = super.getMethodList(mapperClass, tableInfo);
        methodList.removeIf(Insert.class::isInstance);
        methodList.add(new InsertBatch());
        return methodList;
    }
}
