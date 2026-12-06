package caspco.ir.scf.service;

import caspco.ir.scf.model.ScfParam;
import caspco.ir.scf.repository.ScfParamRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ScfParamService {

    @Autowired
    private ScfParamRepository repository;

    private final Map<String, String> paramCache = new ConcurrentHashMap<>();


    @PostConstruct
    public void loadParamsOnStartup() {
        reloadEnabledParams();
    }

    public void reloadEnabledParams() {
        List<ScfParam> enabledParams = repository.findByIsEnable(1);
        paramCache.clear();
        for (ScfParam param : enabledParams) {
            paramCache.put(param.getName(), param.getValue());
        }
    }

    public String getParamValue(String paramName) {
        return paramCache.get(paramName);
    }

}
