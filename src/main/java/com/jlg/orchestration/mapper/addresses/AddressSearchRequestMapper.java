package com.jlg.orchestration.mapper.addresses;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import com.jlg.orchestration.dto.inbound.addresses.AddressSearchRequest;

/**
 * MapStruct mapper that translates the client-facing {@link AddressSearchRequest}
 * into the OLE API request format.
 */
@Mapper
public interface AddressSearchRequestMapper {

	int DEFAULT_LIMIT = 10;
	int DEFAULT_OFFSET = 1;
	String DEFAULT_SORT_BY = "customerName";
	String DEFAULT_SORT_DIR = "desc";

	/**
	 * Maps a client address-search request to the OLE API request format.
	 *
	 * @param request        client-facing request
	 * @param customerNumber value of the inbound {@code X-Customer-Number} header
	 * @return OLE-formatted request ready to send to the downstream service
	 */
	@Mapping(target = "pageIndex", source = "request.limit", qualifiedByName = "limitOrDefault")
	@Mapping(target = "page", source = "request.offset", qualifiedByName = "offsetOrDefault")
	@Mapping(target = "sortBy", source = "request.sortBy", qualifiedByName = "sortByOrDefault")
	@Mapping(target = "sortDir", source = "request.sortDir", qualifiedByName = "sortDirOrDefault")
	@Mapping(target = "customerNumber", source = "customerNumber")
	com.jlg.orchestration.dto.outbound.addresses.AddressSearchRequest toOleRequest(AddressSearchRequest request, String customerNumber);

	@Named("limitOrDefault")
	default int limitOrDefault(Integer limit) {
		return limit == null ? DEFAULT_LIMIT : limit;
	}

	@Named("offsetOrDefault")
	default int offsetOrDefault(Integer offset) {
		return offset == null ? DEFAULT_OFFSET : offset;
	}

	@Named("sortByOrDefault")
	default String sortByOrDefault(String sortBy) {
		return sortBy == null || sortBy.isEmpty() ? DEFAULT_SORT_BY : sortBy;
	}

	@Named("sortDirOrDefault")
	default String sortDirOrDefault(String sortDir) {
		return sortDir == null || sortDir.isEmpty() ? DEFAULT_SORT_DIR : sortDir;
	}
}
