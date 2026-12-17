/*
 * Copyright (C) 2025 Inovatika
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package org.ceskaexpedice.akubra.impl;

import org.apache.commons.io.IOUtils;
import org.ceskaexpedice.akubra.*;
import org.ceskaexpedice.akubra.core.repository.CoreRepository;
import org.ceskaexpedice.akubra.core.repository.RepositoryObject;
import org.ceskaexpedice.akubra.impl.utils.InternalSaxUtils;
import org.ceskaexpedice.akubra.impl.utils.ObjectPropertiesSaxParser;
import org.ceskaexpedice.akubra.misc.MiscHelper;
import org.ceskaexpedice.akubra.processingindex.ProcessingIndex;
import org.ceskaexpedice.akubra.reference.ReferenceFactory;
import org.ceskaexpedice.akubra.relsext.RelsExtHelper;
import org.ceskaexpedice.fedoramodel.DigitalObject;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * AkubraRepositoryImpl
 */
public class AkubraRepositoryImpl implements AkubraRepository {
    private static final Logger LOGGER = Logger.getLogger(AkubraRepositoryImpl.class.getName());

    private CoreRepository coreRepository;
    private RelsExtHelper relsExtHelper;
    private MiscHelper miscHelper;

    public AkubraRepositoryImpl(CoreRepository coreRepository) {
        this.coreRepository = coreRepository;
        this.relsExtHelper = new RelsExtHelperImpl(this);
        this.miscHelper = new MiscHelperImpl(this);
    }

    @Override
    public ReferenceFactory getReferenceFactory() {
        return coreRepository.getReferenceFactory();
    }

    @Override
    public void ingest(DigitalObject digitalObject) {
        coreRepository.ingest(digitalObject);
        coreRepository.getProcessingIndex().commit();
    }

    @Override
    public boolean exists(String pid) {
        return this.coreRepository.exists(pid);
    }

    @Override
    public DigitalObjectWrapper get(String pid) {
        byte[] objectBytes = coreRepository.getAsBytes(pid);
        if(objectBytes == null || objectBytes.length == 0) {
            return null;
        }
        return new DigitalObjectWrapperImpl(objectBytes, this);
    }

    @Override
    public DigitalObjectWrapper export(String pid) {
        RepositoryObject repositoryObject = coreRepository.getAsRepositoryObject(pid);
        if (repositoryObject == null) {
            return null;
        }
        DigitalObject digitalObject = repositoryObject.getDigitalObject();
        coreRepository.resolveArchivedDatastreams(digitalObject);
        InputStream inputStream = coreRepository.marshall(digitalObject);
        byte[] byteArray;
        try {
            byteArray = IOUtils.toByteArray(inputStream);
        } catch (IOException e) {
            throw new RepositoryException(e);
        }
        return new DigitalObjectWrapperImpl(byteArray, this);
    }

    @Override
    public DigitalObjectMetadata getMetadata(String pid) {
        DigitalObjectWrapper digitalObjectWrapper = get(pid);
        if (digitalObjectWrapper == null) {
            return null;
        }
        return new DigitalObjectMetadataImpl(new ObjectPropertiesSaxParser(digitalObjectWrapper.asInputStream()),
                coreRepository.getObjectStorePath(pid));
    }

    @Override
    public void delete(String pid) {
        coreRepository.delete(pid);
    }

    @Override
    public void delete(String pid, boolean deleteDataOfManagedDatastreams, boolean deleteRelationsWithThisAsTarget) {
        coreRepository.delete(pid, deleteDataOfManagedDatastreams, deleteRelationsWithThisAsTarget);
    }

    @Override
    public InputStream marshall(DigitalObject obj) {
        return coreRepository.marshall(obj);
    }

    @Override
    public DigitalObject unmarshall(InputStream inputStream) {
        return coreRepository.unmarshall(inputStream);
    }

    @Override
    public void createXMLDatastream(String pid, String dsId, String mimeType, InputStream xmlContent) {
        RepositoryObject repositoryObject = coreRepository.getAsRepositoryObject(pid);
        if (repositoryObject == null) {
        }
        coreRepository.createXMLDatastream(repositoryObject, dsId, mimeType, xmlContent);
    }

    @Override
    public void createXMLDatastream(String pid, KnownDatastreams dsId, String mimeType, InputStream xmlContent) {
        createXMLDatastream(pid, dsId.toString(), mimeType, xmlContent);
    }

    @Override
    public void updateXMLDatastream(String pid, String dsId, String mimeType, InputStream binaryContent) {
        doWithLock(pid, () -> {
            RepositoryObject repositoryObject = coreRepository.getAsRepositoryObject(pid);
            if (repositoryObject == null) {
                return null;
            }
            coreRepository.deleteDatastream(pid, dsId);
            coreRepository.createXMLDatastream(repositoryObject, dsId, mimeType, binaryContent);
            return null;
        });
    }

    @Override
    public void updateXMLDatastream(String pid, KnownDatastreams dsId, String mimeType, InputStream binaryContent) {
        updateXMLDatastream(pid, dsId.toString(), mimeType, binaryContent);
    }

    @Override
    public void createManagedDatastream(String pid, String dsId, String mimeType, InputStream binaryContent) {
        RepositoryObject repositoryObject = coreRepository.getAsRepositoryObject(pid);
        if (repositoryObject == null) {
            return;
        }
        coreRepository.createManagedDatastream(repositoryObject, dsId, mimeType, binaryContent);
    }

    @Override
    public void createManagedDatastream(String pid, KnownDatastreams dsId, String mimeType, InputStream binaryContent) {
        createManagedDatastream(pid, dsId.toString(), mimeType, binaryContent);
    }

    @Override
    public void updateManagedDatastream(String pid, String dsId, String mimeType, InputStream binaryContent) {
        doWithLock(pid, () -> {
            RepositoryObject repositoryObject = coreRepository.getAsRepositoryObject(pid);
            if (repositoryObject == null) {
                return null;
            }
            coreRepository.deleteDatastream(pid, dsId);
            coreRepository.createManagedDatastream(repositoryObject, dsId, mimeType, binaryContent);
            return null;
        });
    }

    @Override
    public void updateManagedDatastream(String pid, KnownDatastreams dsId, String mimeType, InputStream binaryContent) {
        updateManagedDatastream(pid, dsId.toString(), mimeType, binaryContent);
    }

    @Override
    public void createExternalDatastream(String pid, String dsId, String url, String mimeType) {
        RepositoryObject repositoryObject = coreRepository.getAsRepositoryObject(pid);
        if (repositoryObject == null) {
            return;
        }
        coreRepository.createExternalDatastream(repositoryObject, dsId, url, mimeType);
    }

    @Override
    public void createExternalDatastream(String pid, KnownDatastreams dsId, String url, String mimeType) {
        createExternalDatastream(pid, dsId.toString(), url, mimeType);
    }

    @Override
    public void updateExternalDatastream(String pid, String dsId, String url, String mimeType) {
        doWithLock(pid, () -> {
            RepositoryObject repositoryObject = coreRepository.getAsRepositoryObject(pid);
            if (repositoryObject == null) {
                return null;
            }
            coreRepository.deleteDatastream(pid, dsId);
            coreRepository.createExternalDatastream(repositoryObject, dsId, url, mimeType);
            return null;
        });
    }

    @Override
    public void updateExternalDatastream(String pid, KnownDatastreams dsId, String url, String mimeType) {
        updateExternalDatastream(pid, dsId.toString(), url, mimeType);
    }

    @Override
    public boolean datastreamExists(String pid, String dsId) {
        return coreRepository.datastreamExists(pid, dsId);
    }

    @Override
    public boolean datastreamExists(String pid, KnownDatastreams dsId) {
        return datastreamExists(pid, dsId.toString());
    }

    @Override
    public DatastreamMetadata getDatastreamMetadata(String pid, String dsId) {
        DigitalObjectWrapper digitalObjectWrapper = get(pid);
        if (digitalObjectWrapper == null) {
            return null;
        }
        Map<String, String> datastreamMetadata = InternalSaxUtils.getDatastreamMetadata(digitalObjectWrapper.asInputStream(), dsId);
        return new DatastreamMetadataImpl(datastreamMetadata);
    }

    @Override
    public DatastreamMetadata getDatastreamMetadata(String pid, KnownDatastreams dsId) {
        return getDatastreamMetadata(pid, dsId.toString());
    }

    @Override
    public DatastreamContentWrapper getDatastreamContent(String pid, String dsId) {
        InputStream inputStream = coreRepository.getDatastreamContent(pid, dsId);
        if(inputStream == null) {
            return null;
        }
        return new DatastreamContentWrapperImpl(inputStream);
    }

    @Override
    public DatastreamContentWrapper getDatastreamContent(String pid, KnownDatastreams dsId) {
        return getDatastreamContent(pid, dsId.toString());
    }

    @Override
    public DatastreamRange getDatastreamContentRange(String pid, String dsId, long offset, long length) {
        return coreRepository.getDatastreamContentRange(pid, dsId, offset, length);
    }

    @Override
    public DatastreamRange getDatastreamContentRange(String pid, KnownDatastreams dsId, long offset, long length) {
        return getDatastreamContentRange(pid, dsId.toString(), offset, length);
    }

    @Override
    public void deleteDatastream(String pid, String dsId) {
        coreRepository.deleteDatastream(pid, dsId);
    }

    @Override
    public void deleteDatastream(String pid, KnownDatastreams dsId) {
        deleteDatastream(pid, dsId.toString());
    }

    @Override
    public List<String> getDatastreamNames(String pid) {
        DigitalObjectWrapper digitalObjectWrapper = get(pid);
        if (digitalObjectWrapper == null) {
            return null;
        }
        List<String> datastreamNames = InternalSaxUtils.getDatastreamNames(digitalObjectWrapper.asInputStream());
        return datastreamNames;
    }

    @Override
    public ProcessingIndex pi() {
        return coreRepository.getProcessingIndex();
    }

    @Override
    public RelsExtHelper re() {
        return relsExtHelper;
    }

    @Override
    public MiscHelper mi() {
        return miscHelper;
    }

    @Override
    public <T> T doWithLock(String pid, LockOperation<T> operation) {
        // we do not support read/write for now
        return coreRepository.doWithLock(pid, operation);
    }

    @Override
    public void shutdown() {
        coreRepository.shutdown();
    }

}
